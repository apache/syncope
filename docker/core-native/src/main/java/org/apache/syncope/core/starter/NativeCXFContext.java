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
import org.apache.cxf.common.util.ProxyClassLoaderCache;
import org.apache.cxf.jaxrs.openapi.OpenApiFeature;
import org.apache.syncope.common.rest.api.service.JAXRSService;
import org.apache.syncope.core.rest.cxf.NativeOpenApiScanner;
import org.apache.syncope.core.starter.hints.NativeRESTRuntimeHints;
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
 * <li>replaces the CXF proxy class loader caches with {@link NativeCXFProxyClassLoaderCache}; both caches are replaced
 * because CXF uses {@code InjectionUtils} for {@code @Context} field injection and {@code ProxyHelper} for other
 * on-the-fly proxies;</li>
 * <li>configures CXF's {@code OpenApiFeature} with the explicit list of JAX-RS resource classes, as the Swagger
 * scanner would otherwise look the {@code @Path} interfaces up by scanning the classpath with ClassGraph, which is not
 * supported by the native image.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
public class NativeCXFContext {

    /**
     * CXF {@link ProxyClassLoaderCache} replacement returning the application class loader.
     *
     * <p>
     * CXF creates {@code java.lang.reflect.Proxy} instances through a dedicated
     * {@link org.apache.cxf.common.util.ProxyClassLoader} unless all the interfaces to proxy are part of the CXF or JDK
     * packages: this happens, for example, with the {@code @Context} fields whose type is not a standard JAX-RS context
     * (such as Syncope's {@code SearchContext}).
     * </p>
     *
     * <p>
     * In a native image, proxies can only be created by a known class loader, so passing a custom one makes
     * {@code Proxy.newProxyInstance} fail with {@code Interface(s) not visible to the provided class loader}. The proxy
     * metadata for the interfaces involved is registered by {@link NativeRESTRuntimeHints}, so it is enough to let CXF
     * use the application class loader.
     * </p>
     */
    protected static class NativeCXFProxyClassLoaderCache extends ProxyClassLoaderCache {

        @Override
        public ClassLoader getProxyClassLoader(final ClassLoader parent, final Class<?>[] interfaces) {
            return Thread.currentThread().getContextClassLoader();
        }

        @Override
        public void removeStaleProxyClassLoader(final Class<?> type) {
            // the application class loader is always used, nothing to invalidate
        }
    }

    @Bean
    public static BeanFactoryPostProcessor cxfProxyClassLoaderCacheInitializer() {
        return beanFactory -> {
            NativeCXFProxyClassLoaderCache cache = new NativeCXFProxyClassLoaderCache();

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
            return ClassUtils.forName(className, NativeCXFContext.class.getClassLoader()).getDeclaredField(fieldName);
        } catch (ClassNotFoundException | NoSuchFieldException e) {
            return null;
        }
    }
}
