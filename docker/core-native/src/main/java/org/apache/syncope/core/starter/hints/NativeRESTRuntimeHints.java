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
package org.apache.syncope.core.starter.hints;

import jakarta.ws.rs.core.Context;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.aot.hint.ExecutableMode;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.aot.hint.TypeReference;
import org.springframework.context.support.AbstractApplicationContext;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;
import org.springframework.util.ClassUtils;

/**
 * Registers the hints needed by CXF to build the JAX-RS endpoints out of the Syncope REST services.
 *
 * <p>
 * CXF discovers resource methods by iterating {@link Class#getMethods()} of each service bean and by looking up the
 * JAX-RS annotations ({@code @Path}, {@code @GET}, {@code @Consumes}, ...) on both the implementation class and the
 * service interface it implements. In a native image neither of them is available unless explicitly registered for
 * reflection: {@code getMethods()} returns no methods at all for unregistered classes and annotations are only
 * retained for registered elements (and annotation types). When that happens CXF finds no resource method, discards
 * every {@code ClassResourceInfo} and fails with {@code No resource classes found}.
 * </p>
 */
public class NativeRESTRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Packages holding the JAX-RS service implementations, providers and filters.
     */
    private static final List<String> SERVICE_IMPLEMENTATIONS_PACKAGES = List.of(
            "org.apache.syncope.core.rest.cxf",
            "org.apache.syncope.core.keymaster.rest.cxf");

    /**
     * Packages holding the JAX-RS service interfaces (annotated with {@code @Path} and HTTP method annotations).
     */
    private static final List<String> SERVICE_INTERFACES_PACKAGES = List.of(
            "org.apache.syncope.common.rest.api.service",
            "org.apache.syncope.common.keymaster.rest.api.service");

    /**
     * Interface that CXF adds to the dynamic proxies it creates to inject {@code @Context} fields.
     */
    private static final String THREAD_LOCAL_PROXY = "org.apache.cxf.jaxrs.impl.tl.ThreadLocalProxy";

    /**
     * CXF classes holding the proxy class loader caches replaced by {@link NativeCXFContext}.
     */
    private static final List<String> PROXY_CLASS_LOADER_CACHE_HOLDERS = List.of(
            "org.apache.cxf.jaxrs.utils.InjectionUtils",
            "org.apache.cxf.common.util.ProxyHelper");

    /**
     * JAX-RS service providers loaded through the {@code META-INF/services} descriptors.
     */
    private static final List<String> JAXRS_SERVICE_PROVIDERS = List.of(
            "org.apache.cxf.jaxrs.impl.RuntimeDelegateImpl");

    /**
     * CXF {@code ThreadLocalProxy} implementations which are looked up by name (and thus need reflection hints).
     */
    private static final List<String> CXF_THREAD_LOCAL_CONTEXTS = List.of(
            "org.apache.cxf.jaxrs.impl.tl.ThreadLocalHttpServletRequest",
            "org.apache.cxf.jaxrs.impl.tl.ThreadLocalHttpServletResponse",
            "org.apache.cxf.jaxrs.impl.tl.ThreadLocalServletConfig",
            "org.apache.cxf.jaxrs.impl.tl.ThreadLocalServletContext");

    /**
     * CXF descriptor listing the bus extensions to be loaded and instantiated reflectively.
     */
    private static final String CXF_BUS_EXTENSIONS = "classpath*:META-INF/cxf/bus-extensions.txt";

    /**
     * JDK collections / maps instantiated reflectively by CXF when injecting {@code @QueryParam}, {@code @HeaderParam},
     * {@code @BeanParam}, ... values into collection- or map-typed fields and parameters (see
     * {@code InjectionUtils#getCollectionType} and {@code InjectionUtils#createMap}).
     */
    private static final List<String> JAXRS_INJECTION_COLLECTIONS = List.of(
            "java.util.ArrayList",
            "java.util.LinkedList",
            "java.util.ArrayDeque",
            "java.util.HashSet",
            "java.util.LinkedHashSet",
            "java.util.TreeSet",
            "java.util.HashMap",
            "java.util.LinkedHashMap",
            "java.util.TreeMap",
            "java.util.concurrent.ConcurrentHashMap");

    /**
     * CXF's {@code SearchBean} is instantiated by the FIQL parser and its properties are accessed reflectively.
     */
    private static final List<String> JAXRS_SEARCH_BEANS = List.of(
            "org.apache.cxf.jaxrs.ext.search.SearchBean");

    /**
     * JAX-RS annotations looked up by CXF (and by the OpenAPI feature) when scanning resource classes.
     */
    private static final List<String> JAXRS_ANNOTATIONS = List.of(
            "jakarta.ws.rs.BeanParam",
            "jakarta.ws.rs.Consumes",
            "jakarta.ws.rs.CookieParam",
            "jakarta.ws.rs.DELETE",
            "jakarta.ws.rs.DefaultValue",
            "jakarta.ws.rs.FormParam",
            "jakarta.ws.rs.GET",
            "jakarta.ws.rs.HEAD",
            "jakarta.ws.rs.HeaderParam",
            "jakarta.ws.rs.HttpMethod",
            "jakarta.ws.rs.MatrixParam",
            "jakarta.ws.rs.OPTIONS",
            "jakarta.ws.rs.PATCH",
            "jakarta.ws.rs.POST",
            "jakarta.ws.rs.PUT",
            "jakarta.ws.rs.Path",
            "jakarta.ws.rs.PathParam",
            "jakarta.ws.rs.Produces",
            "jakarta.ws.rs.QueryParam",
            "jakarta.ws.rs.core.Context");

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        SERVICE_IMPLEMENTATIONS_PACKAGES.forEach(packageName
                -> registerServiceImplementationHints(hints, packageName, classLoader));

        SERVICE_INTERFACES_PACKAGES.forEach(packageName
                -> registerTypes(hints, packageName, classLoader));

        JAXRS_ANNOTATIONS.forEach(annotation -> hints.reflection().
                registerTypeIfPresent(classLoader, annotation, MemberCategory.INVOKE_PUBLIC_METHODS));

        PROXY_CLASS_LOADER_CACHE_HOLDERS.forEach(type -> hints.reflection().registerTypeIfPresent(
                classLoader, type, MemberCategory.ACCESS_DECLARED_FIELDS, MemberCategory.INVOKE_PUBLIC_METHODS));

        registerCxfBusExtensions(hints, classLoader);

        JAXRS_SERVICE_PROVIDERS.forEach(provider -> hints.reflection().registerTypeIfPresent(
                classLoader, provider,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS, MemberCategory.INVOKE_PUBLIC_METHODS));

        CXF_THREAD_LOCAL_CONTEXTS.forEach(context -> hints.reflection().registerTypeIfPresent(
                classLoader, context,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS,
                MemberCategory.ACCESS_DECLARED_FIELDS));

        registerSpringContextListenerHints(hints);

        JAXRS_INJECTION_COLLECTIONS.forEach(type -> hints.reflection().registerTypeIfPresent(
                classLoader, type, MemberCategory.INVOKE_DECLARED_CONSTRUCTORS));

        JAXRS_SEARCH_BEANS.forEach(type -> hints.reflection().registerTypeIfPresent(
                classLoader, type,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS));
    }

    /**
     * {@code CXFServlet#addListener} registers the servlet itself as a listener of the Spring application context (so
     * that the bus is closed together with the context) by reflectively accessing the private field
     * {@code AbstractApplicationContext#earlyApplicationListeners} and invoking {@code getApplicationListeners()}:
     * without these hints the servlet cannot be initialized at all.
     */
    private static void registerSpringContextListenerHints(final RuntimeHints hints) {
        hints.reflection().registerType(AbstractApplicationContext.class, builder -> builder.
                withField("earlyApplicationListeners").
                withMethod("getApplicationListeners", List.of(), ExecutableMode.INVOKE));
    }

    /**
     * CXF loads and instantiates the classes listed in the {@code META-INF/cxf/bus-extensions.txt} descriptors found on
     * the classpath: without reflection hints neither the transport factories (e.g. the HTTP one) nor the other bus
     * extensions can be created, and the server fails with {@code No DestinationFactory was found}.
     */
    private static void registerCxfBusExtensions(final RuntimeHints hints, final ClassLoader classLoader) {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(classLoader);
        try {
            for (Resource resource : resolver.getResources(CXF_BUS_EXTENSIONS)) {
                for (String line : new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8).
                        lines().toList()) {

                    String[] entries = line.trim().split(":");
                    // each line is className[:interfaceName[:flags]]
                    for (int i = 0; i < Math.min(entries.length, 2); i++) {
                        String entry = entries[i].trim();
                        if (!entry.isEmpty() && !entry.startsWith("#")) {
                            hints.reflection().registerTypeIfPresent(classLoader, entry,
                                    MemberCategory.ACCESS_DECLARED_FIELDS,
                                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                                    MemberCategory.INVOKE_PUBLIC_METHODS);
                        }
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + CXF_BUS_EXTENSIONS, e);
        }
    }

    private static void registerServiceImplementationHints(
            final RuntimeHints hints, final String packageName, final ClassLoader classLoader) {

        for (String className : classNames(packageName, classLoader)) {
            Class<?> type = loadClass(className, classLoader);
            hints.reflection().registerType(
                    type, MemberCategory.ACCESS_DECLARED_FIELDS, MemberCategory.INVOKE_PUBLIC_METHODS);

            // CXF injects @Context fields by wrapping them in a JDK proxy (see InjectionUtils.createThreadLocalProxy)
            for (Class<?> current = type; current != null && current != Object.class;
                    current = current.getSuperclass()) {

                for (Field field : current.getDeclaredFields()) {
                    if (field.isAnnotationPresent(Context.class)) {
                        hints.proxies().registerJdkProxy(
                                TypeReference.of(field.getType()), TypeReference.of(THREAD_LOCAL_PROXY));
                    }
                }
            }
        }
    }

    private static void registerTypes(
            final RuntimeHints hints, final String packageName, final ClassLoader classLoader) {

        for (String className : classNames(packageName, classLoader)) {
            hints.reflection().registerTypeIfPresent(
                    classLoader, className, MemberCategory.INVOKE_PUBLIC_METHODS);
        }
    }

    private static Class<?> loadClass(final String className, final ClassLoader classLoader) {
        try {
            return ClassUtils.forName(className, classLoader);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Could not load " + className, e);
        }
    }

    private static Set<String> classNames(final String packageName, final ClassLoader classLoader) {
        Set<String> classNames = new LinkedHashSet<>();

        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(classLoader);
        SimpleMetadataReaderFactory metadataReaderFactory = new SimpleMetadataReaderFactory(classLoader);
        try {
            for (Resource resource : resolver.
                    getResources("classpath*:" + packageName.replace('.', '/') + "/**/*.class")) {

                String className = metadataReaderFactory.getMetadataReader(resource).getClassMetadata().getClassName();
                if (className.indexOf('$') == -1) {
                    classNames.add(className);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not scan " + packageName, e);
        }

        return classNames;
    }
}
