/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.syncope.core.starter;

import jakarta.ws.rs.Path;
import java.lang.reflect.Field;
import java.util.LinkedHashSet;
import java.util.Set;
import org.apache.cxf.jaxrs.openapi.OpenApiFeature;
import org.apache.syncope.common.rest.api.service.JAXRSService;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

/**
 * CXF customizations needed by the native image:
 * <ul>
 * <li>replaces the CXF proxy class loader caches with {@link NativeCxfProxyClassLoaderCache}; both caches are replaced
 * because CXF uses {@code InjectionUtils} for {@code @Context} field injection and {@code ProxyHelper} for other
 * on-the-fly proxies;</li>
 * <li>configures CXF's {@code OpenApiFeature} with the explicit list of JAX-RS resource classes, as the Swagger
 * scanner would otherwise look the {@code @Path} interfaces up by scanning the classpath with ClassGraph, which is not
 * supported by the native image.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
public class NativeCxfContext {

    @Bean
    public static BeanFactoryPostProcessor cxfProxyClassLoaderCacheInitializer() {
        return beanFactory -> {
            NativeCxfProxyClassLoaderCache cache = new NativeCxfProxyClassLoaderCache();

            setStaticField("org.apache.cxf.jaxrs.utils.InjectionUtils", "proxyClassLoaderCache", cache);
            setInstanceField("org.apache.cxf.common.util.ProxyHelper", "proxyClassLoaderCache", cache);
        };
    }

    @Bean
    public static BeanPostProcessor openApiResourceClassesInitializer(
            final ConfigurableListableBeanFactory beanFactory) {
        return new BeanPostProcessor() {

            @Override
            public Object postProcessAfterInitialization(final Object bean, final String beanName) {
                if (bean instanceof OpenApiFeature openApiFeature) {
                    openApiFeature.setResourcePackages(Set.of());
                    openApiFeature.setResourceClasses(resourceClasses(beanFactory));
                    openApiFeature.setScannerClass(NativeOpenApiScanner.class.getName());
                }
                return bean;
            }
        };
    }

    /**
     * Collects the {@code @Path}-annotated interfaces registered as {@link JAXRSService} beans; Syncope declares all
     * JAX-RS annotations on the service interfaces (in {@code common/*}{@code /rest-api}), not on the implementations.
     *
     * @param beanFactory bean factory used to look the {@link JAXRSService} bean types up without instantiating them
     * @return names of the JAX-RS resource classes
     */
    private static Set<String> resourceClasses(final ConfigurableListableBeanFactory beanFactory) {
        Set<String> resourceClasses = new LinkedHashSet<>();
        for (String beanName : beanFactory.getBeanNamesForType(JAXRSService.class)) {
            Class<?> type = beanFactory.getType(beanName);
            if (type == null) {
                continue;
            }
            if (type.isAnnotationPresent(Path.class)) {
                resourceClasses.add(type.getName());
            }
            ClassUtils.getAllInterfacesForClassAsSet(type).stream().
                    filter(iface -> iface.isAnnotationPresent(Path.class)).
                    map(Class::getName).
                    forEach(resourceClasses::add);
        }
        return resourceClasses;
    }

    private static void setStaticField(final String className, final String fieldName, final Object value) {
        Field field = findField(className, fieldName);
        if (field != null) {
            ReflectionUtils.makeAccessible(field);
            ReflectionUtils.setField(field, null, value);
        }
    }

    private static void setInstanceField(final String className, final String fieldName, final Object value) {
        Field holderField = findField(className, "HELPER");
        Field field = findField(className, fieldName);
        if (holderField != null && field != null) {
            ReflectionUtils.makeAccessible(holderField);
            Object holder = ReflectionUtils.getField(holderField, null);
            if (holder != null) {
                ReflectionUtils.makeAccessible(field);
                ReflectionUtils.setField(field, holder, value);
            }
        }
    }

    private static Field findField(final String className, final String fieldName) {
        try {
            return ClassUtils.forName(className, NativeCxfContext.class.getClassLoader()).
                    getDeclaredField(fieldName);
        } catch (ClassNotFoundException | NoSuchFieldException e) {
            return null;
        }
    }
}
