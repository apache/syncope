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

import org.apache.cxf.common.util.ProxyClassLoaderCache;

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
 * metadata for the interfaces involved is registered by {@link NativeRestRuntimeHints}, so it is enough to let CXF
 * use the application class loader.
 * </p>
 */
public class NativeCXFProxyClassLoaderCache extends ProxyClassLoaderCache {

    @Override
    public ClassLoader getProxyClassLoader(final ClassLoader parent, final Class<?>[] interfaces) {
        return Thread.currentThread().getContextClassLoader();
    }

    @Override
    public void removeStaleProxyClassLoader(final Class<?> type) {
        // the application class loader is always used, nothing to invalidate
    }
}
