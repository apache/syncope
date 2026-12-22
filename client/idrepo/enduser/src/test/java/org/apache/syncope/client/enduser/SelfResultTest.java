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
package org.apache.syncope.client.enduser;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.syncope.client.enduser.commons.EnduserConstants;
import org.apache.syncope.client.enduser.pages.Dashboard;
import org.apache.syncope.client.enduser.pages.EditUser;
import org.apache.syncope.client.enduser.pages.Login;
import org.apache.syncope.client.enduser.pages.SelfResult;
import org.apache.syncope.client.ui.commons.Constants;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.link.BookmarkablePageLink;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.junit.jupiter.api.Test;

public class SelfResultTest extends AbstractTest {

    private static final AtomicBoolean INITIALIZED = new AtomicBoolean();

    private static class UnsafeLandingPage extends WebPage {

        private static final long serialVersionUID = 1L;

        static {
            INITIALIZED.set(true);
        }
    }

    private static PageParameters parameters(final String landingPage) {
        PageParameters parameters = new PageParameters();
        parameters.add(Constants.NOTIFICATION_TITLE_PARAM, "title");
        parameters.add(Constants.NOTIFICATION_MSG_PARAM, "message");
        parameters.add(EnduserConstants.LANDING_PAGE, landingPage);
        return parameters;
    }

    @Test
    public void landingPageNotAllowed() {
        TESTER.startPage(SelfResult.class, parameters(UnsafeLandingPage.class.getName()));
        TESTER.assertRenderedPage(SelfResult.class);

        assertFalse(INITIALIZED.get());

        BookmarkablePageLink<?> loginLink = (BookmarkablePageLink<?>) TESTER.
                getComponentFromLastRenderedPage("body:contentWrapper:content:login");
        assertSame(Login.class, loginLink.getPageClass());
    }

    @Test
    public void landingPageDefaultAllowed() {
        TESTER.startPage(SelfResult.class, parameters(Dashboard.class.getName()));
        TESTER.assertRenderedPage(SelfResult.class);

        BookmarkablePageLink<?> loginLink = (BookmarkablePageLink<?>) TESTER.
                getComponentFromLastRenderedPage("body:contentWrapper:content:login");
        assertSame(Dashboard.class, loginLink.getPageClass());
    }

    @Test
    public void landingPageConfigured() {
        PROPS.getPage().put("edituser", EditUser.class);
        try {
            TESTER.startPage(SelfResult.class, parameters(EditUser.class.getName()));
            TESTER.assertRenderedPage(SelfResult.class);

            BookmarkablePageLink<?> loginLink = (BookmarkablePageLink<?>) TESTER.
                    getComponentFromLastRenderedPage("body:contentWrapper:content:login");
            assertSame(EditUser.class, loginLink.getPageClass());
        } finally {
            PROPS.getPage().remove("edituser");
        }
    }
}
