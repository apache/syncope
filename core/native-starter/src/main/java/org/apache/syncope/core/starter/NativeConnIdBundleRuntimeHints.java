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

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.aot.hint.TypeReference;

/**
 * Registers the reflection hints needed to configure the connector bundles at run time.
 *
 * <p>
 * ConnId applies the connector configuration by looking the getters and setters of the {@code *Configuration} class up
 * and invoking them reflectively. Those classes are defined at run time by ConnId's {@code BundleClassLoader} from the
 * bundle jars and are not part of the application classpath, so no tracing agent can record them: the configuration
 * classes are therefore collected from the bundle jars themselves - which the image build classpath contains, see the
 * antrun execution in pom.xml - and registered by name. Native Image matches the reflection metadata of the classes
 * defined by custom class loaders by name, so registering it here is enough.
 * </p>
 */
public class NativeConnIdBundleRuntimeHints implements RuntimeHintsRegistrar {

    private static final Logger LOG = LoggerFactory.getLogger(NativeConnIdBundleRuntimeHints.class);

    /**
     * ConnId locations, comma-separated; read from the system properties if set, from {@link #PROPERTIES} otherwise.
     */
    private static final String LOCATIONS_PROPERTY = "provisioning.connIdLocation";

    private static final String PROPERTIES = "core-native.properties";

    private static final String CLASS_SUFFIX = ".class";

    private static final String CONFIGURATION_CLASS_SUFFIX = "Configuration" + CLASS_SUFFIX;

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        bundleLocations(classLoader).stream().
                flatMap(location -> configurationClasses(location).stream()).
                forEach(className -> hints.reflection().registerType(
                        TypeReference.of(className),
                        MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                        MemberCategory.INVOKE_PUBLIC_METHODS));
    }

    private static List<Path> bundleLocations(final ClassLoader classLoader) {
        String locations = System.getProperty(LOCATIONS_PROPERTY);
        if (locations == null) {
            locations = property(classLoader, LOCATIONS_PROPERTY);
        }
        if (locations == null) {
            return List.of();
        }

        List<Path> bundleLocations = new ArrayList<>();
        for (String location : locations.split(",")) {
            try {
                URI uri = URI.create(location.trim());
                if ("file".equals(uri.getScheme())) {
                    bundleLocations.add(Path.of(uri));
                }
            } catch (RuntimeException e) {
                LOG.warn("Invalid ConnId location {}", location, e);
            }
        }
        return bundleLocations;
    }

    private static String property(final ClassLoader classLoader, final String name) {
        try (InputStream in = classLoader.getResourceAsStream(PROPERTIES)) {
            if (in == null) {
                LOG.debug("{} not found, no ConnId configuration class will be registered", PROPERTIES);
                return null;
            }

            Properties properties = new Properties();
            properties.load(in);
            return properties.getProperty(name);
        } catch (IOException e) {
            LOG.warn("Could not read {}", PROPERTIES, e);
            return null;
        }
    }

    private static List<String> configurationClasses(final Path location) {
        if (!Files.isDirectory(location)) {
            LOG.debug("{} is not a directory, no ConnId configuration class will be registered", location);
            return List.of();
        }

        List<String> classNames = new ArrayList<>();
        try (Stream<Path> jars = Files.list(location)) {
            jars.filter(jar -> jar.getFileName().toString().endsWith(".jar")).
                    forEach(jar -> classNames.addAll(jarConfigurationClasses(jar)));
        } catch (IOException e) {
            LOG.warn("Could not list {}", location, e);
        }
        return classNames;
    }

    private static List<String> jarConfigurationClasses(final Path jar) {
        List<String> classNames = new ArrayList<>();
        try (JarFile jarFile = new JarFile(jar.toFile())) {
            jarFile.stream().
                    map(JarEntry::getName).
                    filter(entry -> entry.endsWith(CONFIGURATION_CLASS_SUFFIX) && !entry.contains("$")).
                    map(entry -> entry.substring(0, entry.length() - CLASS_SUFFIX.length()).replace('/', '.')).
                    forEach(classNames::add);
        } catch (IOException e) {
            LOG.warn("Could not read {}", jar, e);
        }
        return classNames;
    }
}
