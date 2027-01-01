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
package org.apache.syncope.core.provisioning.java.pushpull;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import java.util.concurrent.FutureTask;
import org.apache.syncope.core.persistence.api.entity.task.PullTask;
import org.apache.syncope.core.provisioning.api.pushpull.InboundActions;
import org.apache.syncope.core.provisioning.api.pushpull.SyncopePullResultHandler;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.junit.jupiter.api.Test;

class SyncopeResultHandlerDispatcherTest {

    private static class TestDispatcher
            extends SyncopeResultHandlerDispatcher<PullTask, InboundActions, SyncopePullResultHandler> {

        TestDispatcher() {
            tpte = Optional.empty();
        }

        void add(final FutureTask<?> task) {
            futures.add(task);
        }
    }

    @Test
    void shutdownRethrowsDelegatedAdministrationException() {
        DelegatedAdministrationException denial =
                new DelegatedAdministrationException("/odd", "USER", "userKey");
        FutureTask<Void> task = new FutureTask<>(() -> {
            throw denial;
        });
        task.run();

        TestDispatcher dispatcher = new TestDispatcher();
        dispatcher.add(task);

        DelegatedAdministrationException thrown =
                assertThrows(DelegatedAdministrationException.class, dispatcher::shutdown);
        assertSame(denial, thrown);
    }

    @Test
    void shutdownIgnoresOtherErrors() {
        FutureTask<Void> task = new FutureTask<>(() -> {
            throw new IllegalStateException("failure");
        });
        task.run();

        TestDispatcher dispatcher = new TestDispatcher();
        dispatcher.add(task);

        dispatcher.shutdown();
    }
}
