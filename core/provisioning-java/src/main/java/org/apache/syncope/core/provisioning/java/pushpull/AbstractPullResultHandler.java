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

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.syncope.common.lib.AnyOperations;
import org.apache.syncope.common.lib.request.AnyCR;
import org.apache.syncope.common.lib.request.AnyObjectCR;
import org.apache.syncope.common.lib.request.AnyUR;
import org.apache.syncope.common.lib.request.StringPatchItem;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.to.AnyTO;
import org.apache.syncope.common.lib.to.MembershipTO;
import org.apache.syncope.common.lib.to.Provision;
import org.apache.syncope.common.lib.to.ProvisioningReport;
import org.apache.syncope.common.lib.types.AnyEntitlement;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.MatchType;
import org.apache.syncope.common.lib.types.MatchingRule;
import org.apache.syncope.common.lib.types.OpEvent;
import org.apache.syncope.common.lib.types.PatchOperation;
import org.apache.syncope.common.lib.types.PullMode;
import org.apache.syncope.common.lib.types.ResourceOperation;
import org.apache.syncope.common.lib.types.TaskType;
import org.apache.syncope.common.lib.types.UnmatchingRule;
import org.apache.syncope.core.persistence.api.dao.AnyObjectDAO;
import org.apache.syncope.core.persistence.api.dao.AnyTypeDAO;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.dao.RemediationDAO;
import org.apache.syncope.core.persistence.api.dao.TaskDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Any;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.Remediation;
import org.apache.syncope.core.persistence.api.entity.anyobject.AnyObject;
import org.apache.syncope.core.persistence.api.entity.group.Group;
import org.apache.syncope.core.persistence.api.entity.task.PullTask;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.persistence.api.utils.RealmUtils;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.PropagationByResource;
import org.apache.syncope.core.provisioning.api.ProvisioningManager;
import org.apache.syncope.core.provisioning.api.job.JobExecutionException;
import org.apache.syncope.core.provisioning.api.notification.NotificationManager;
import org.apache.syncope.core.provisioning.api.propagation.PropagationException;
import org.apache.syncope.core.provisioning.api.pushpull.AnyPullResultHandler;
import org.apache.syncope.core.provisioning.api.pushpull.IgnoreProvisionException;
import org.apache.syncope.core.provisioning.api.pushpull.InboundActions;
import org.apache.syncope.core.provisioning.api.rules.InboundMatch;
import org.apache.syncope.core.provisioning.java.utils.ConnObjectUtils;
import org.apache.syncope.core.spring.security.AccessTokenManager;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.identityconnectors.framework.common.objects.SyncDelta;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public abstract class AbstractPullResultHandler
        extends AbstractSyncopeResultHandler<PullTask, InboundActions>
        implements AnyPullResultHandler {

    protected record PendingManager(Optional<String> value, AnyEntitlement operation) {

    }

    @Autowired
    protected InboundMatcher inboundMatcher;

    @Autowired
    protected NotificationManager notificationManager;

    @Autowired
    protected AuditManager auditManager;

    @Autowired
    protected AccessTokenManager accessTokenManager;

    @Autowired
    protected ConnObjectUtils connObjectUtils;

    @Autowired
    protected AnyTypeDAO anyTypeDAO;

    @Autowired
    protected TaskDAO taskDAO;

    @Autowired
    protected RemediationDAO remediationDAO;

    @Autowired
    protected EntityFactory entityFactory;

    @Autowired
    protected UserDAO userDAO;

    @Autowired
    protected GroupDAO groupDAO;

    @Autowired
    protected AnyObjectDAO anyObjectDAO;

    protected final Map<String, PendingManager> uManagers = new HashMap<>();

    protected final Map<String, PendingManager> gManagers = new HashMap<>();

    protected Set<String> authRealms(final String entitlement, final String realm) {
        return RealmUtils.getEffective(
                AuthContextUtils.getAuthorizations().getOrDefault(entitlement, Set.of()),
                realm);
    }

    protected String entitlement(final Any any, final AnyEntitlement operation) {
        return switch (any.getType().getKind()) {
            case USER -> switch (operation) {
                case CREATE -> IdRepoEntitlement.USER_CREATE;
                case UPDATE -> IdRepoEntitlement.USER_UPDATE;
                case DELETE -> IdRepoEntitlement.USER_DELETE;
                default -> throw new IllegalArgumentException("Unsupported operation " + operation);
            };
            case GROUP -> switch (operation) {
                case CREATE -> IdRepoEntitlement.GROUP_CREATE;
                case UPDATE -> IdRepoEntitlement.GROUP_UPDATE;
                case DELETE -> IdRepoEntitlement.GROUP_DELETE;
                default -> throw new IllegalArgumentException("Unsupported operation " + operation);
            };
            case ANY_OBJECT -> operation.getFor(any.getType().getKey());
            default -> throw new IllegalArgumentException("Unsupported kind " + any.getType().getKind());
        };
    }

    protected void securityChecks(final Any any, final AnyEntitlement operation) {
        String realm = any.getRealm().getFullPath();
        String entitlement = entitlement(any, operation);

        switch (any.getType().getKind()) {
            case USER -> userDAO.securityChecks(
                    authRealms(entitlement, realm),
                    any.getKey(),
                    realm,
                    userDAO.findAllGroupKeys((User) any));

            case GROUP -> groupDAO.securityChecks(
                    authRealms(entitlement, realm),
                    any.getKey(),
                    realm);

            case ANY_OBJECT -> anyObjectDAO.securityChecks(
                    authRealms(entitlement, realm),
                    any.getKey(),
                    realm,
                    anyObjectDAO.findAllGroupKeys((AnyObject) any));

            default -> throw new IllegalArgumentException("Unsupported kind " + any.getType().getKind());
        }
    }

    protected void managerSecurityChecks(
            final Any any,
            final AnyEntitlement operation,
            final String uManagerKey,
            final String gManagerKey) {

        Set<String> authRealms = AuthContextUtils.getAuthorizations().
                getOrDefault(entitlement(any, operation), Set.of());

        if (uManagerKey != null) {
            userDAO.findById(uManagerKey).
                    filter(manager -> !manager.getUsername().equals(AuthContextUtils.getUsername())).
                    ifPresent(manager -> userDAO.securityChecks(
                            authRealms,
                            manager.getKey(),
                            manager.getRealm().getFullPath(),
                            userDAO.findAllGroupKeys(manager)));
        }

        if (gManagerKey != null) {
            groupDAO.securityChecksForMemberships(authRealms, Set.of(gManagerKey));
        }
    }

    protected void securityChecks(final AnyCR anyCR, final AnyTypeKind anyTypeKind, final String anyType) {
        String realm = Optional.ofNullable(anyCR.getRealm()).
                orElseGet(() -> profile.getTask().getDestinationRealm().getFullPath());

        Set<String> groups = Set.of();
        if (anyCR instanceof UserCR userCR) {
            groups = userCR.getMemberships().stream().
                    filter(Objects::nonNull).
                    map(MembershipTO::getGroupKey).
                    filter(Objects::nonNull).
                    collect(Collectors.toSet());
        } else if (anyCR instanceof AnyObjectCR anyObjectCR) {
            groups = anyObjectCR.getMemberships().stream().
                    filter(Objects::nonNull).
                    map(MembershipTO::getGroupKey).
                    filter(Objects::nonNull).
                    collect(Collectors.toSet());
        }

        switch (anyTypeKind) {
            case USER -> userDAO.securityChecks(
                    authRealms(IdRepoEntitlement.USER_CREATE, realm),
                    null,
                    realm,
                    groups);

            case GROUP -> groupDAO.securityChecks(
                    authRealms(IdRepoEntitlement.GROUP_CREATE, realm),
                    null,
                    realm);

            case ANY_OBJECT -> anyObjectDAO.securityChecks(
                    authRealms(AnyEntitlement.CREATE.getFor(anyType), realm),
                    null,
                    realm,
                    groups);

            default -> throw new IllegalArgumentException("Unsupported kind " + anyTypeKind);
        }
    }

    protected abstract String getName(AnyTO anyTO);

    protected abstract String getName(AnyCR anyCR);

    protected abstract ProvisioningManager<?, ?> provisioningManager();

    protected abstract AnyTO doCreate(AnyCR anyCR, SyncDelta delta);

    protected abstract AnyUR doUpdate(AnyTO before, AnyUR anyUR, SyncDelta delta, ProvisioningReport result);

    @Transactional(rollbackFor = Throwable.class, propagation = Propagation.REQUIRES_NEW)
    @Override
    public boolean handle(final SyncDelta delta) {
        Provision provision = null;
        try {
            provision = profile.getTask().getResource().
                    getProvisionByObjectClass(delta.getObject().getObjectClass().getObjectClassValue()).
                    orElseThrow(() -> new JobExecutionException(
                            "No provision found on " + profile.getTask().getResource()
                            + " for " + delta.getObject().getObjectClass()));

            String anyType = provision.getAnyType();
            OpEvent.Outcome latestResult = doHandle(
                    delta,
                    provision,
                    anyTypeDAO.findById(anyType).
                            orElseThrow(() -> new NotFoundException("AnyType " + anyType)).
                            getKind());

            LOG.debug("Successfully handled {}", delta);

            if (stopRequested) {
                LOG.debug("Stop was requested");
                return false;
            }

            if (profile.getTask().getPullMode() != PullMode.INCREMENTAL) {
                return true;
            }
            return latestResult == OpEvent.Outcome.SUCCESS;
        } catch (IgnoreProvisionException e) {
            ProvisioningReport ignoreResult = new ProvisioningReport();
            ignoreResult.setOperation(ResourceOperation.NONE);
            ignoreResult.setAnyType(provision == null
                    ? anyUtils().anyTypeKind().name() : provision.getAnyType());
            ignoreResult.setStatus(ProvisioningReport.Status.IGNORE);
            ignoreResult.setMessage(e.getMessage());
            ignoreResult.setKey(null);
            ignoreResult.setUidValue(delta.getUid().getUidValue());
            ignoreResult.setName(delta.getObject().getName().getNameValue());
            profile.getResults().add(ignoreResult);

            LOG.warn("Ignoring during pull", e);

            return true;
        } catch (JobExecutionException e) {
            LOG.error("Pull failed", e);

            return false;
        }
    }

    protected void throwIgnoreProvisionException(final SyncDelta delta, final Exception exception) {
        DelegatedAdministrationException delegatedAdministrationException = ExceptionUtils.getThrowableList(exception).
                stream().
                filter(DelegatedAdministrationException.class::isInstance).
                map(DelegatedAdministrationException.class::cast).
                findFirst().orElse(null);
        if (delegatedAdministrationException != null) {
            throw delegatedAdministrationException;
        }

        if (exception instanceof IgnoreProvisionException) {
            throw IgnoreProvisionException.class.cast(exception);
        }

        IgnoreProvisionException ipe = null;
        for (InboundActions action : profile.getActions()) {
            if (ipe == null) {
                ipe = action.onError(profile, delta, exception);
            }
        }
        if (ipe != null) {
            throw ipe;
        }
    }

    protected OpEvent.Outcome provision(
            final UnmatchingRule rule,
            final SyncDelta delta,
            final AnyTypeKind anyTypeKind,
            final Provision provision) throws JobExecutionException {

        if (!profile.getTask().isPerformCreate()) {
            LOG.debug("PullTask not configured for create");
            end(Optional.empty(),
                    provision.getAnyType(),
                    UnmatchingRule.toOp(rule), OpEvent.Outcome.SUCCESS,
                    null,
                    null,
                    delta);
            return OpEvent.Outcome.SUCCESS;
        }

        AnyCR req = connObjectUtils.getAnyCR(
                delta.getObject(),
                profile.getTask(),
                anyTypeKind,
                provision,
                true);
        if (rule == UnmatchingRule.ASSIGN) {
            req.getResources().add(profile.getTask().getResource().getKey());
        }

        ProvisioningReport result = new ProvisioningReport();
        result.setOperation(ResourceOperation.CREATE);
        result.setAnyType(provision.getAnyType());
        result.setStatus(ProvisioningReport.Status.SUCCESS);
        result.setName(getName(req));
        result.setUidValue(delta.getUid().getUidValue());

        securityChecks(req, anyTypeKind, provision.getAnyType());

        if (profile.isDryRun()) {
            result.setKey(null);
            end(Optional.empty(),
                    provision.getAnyType(),
                    UnmatchingRule.toOp(rule),
                    OpEvent.Outcome.SUCCESS,
                    null,
                    null,
                    delta);
            return OpEvent.Outcome.SUCCESS;
        }

        Object output;
        OpEvent.Outcome resultStatus;
        try {
            for (InboundActions action : profile.getActions()) {
                if (rule == UnmatchingRule.ASSIGN) {
                    action.beforeAssign(profile, delta, req);
                } else if (rule == UnmatchingRule.PROVISION) {
                    action.beforeProvision(profile, delta, req);
                }
            }
            securityChecks(req, anyTypeKind, provision.getAnyType());
            result.setName(getName(req));

            Optional<String> uManager = Optional.ofNullable(req.getuManager());
            req.setuManager(null);
            Optional<String> gManager = Optional.ofNullable(req.getgManager());
            req.setgManager(null);

            AnyTO created = doCreate(req, delta);
            output = created;
            result.setKey(created.getKey());
            result.setName(getName(created));
            resultStatus = OpEvent.Outcome.SUCCESS;

            uManager.ifPresent(v -> uManagers.put(
                    created.getKey(), new PendingManager(Optional.of(v), AnyEntitlement.CREATE)));
            gManager.ifPresent(v -> gManagers.put(
                    created.getKey(), new PendingManager(Optional.of(v), AnyEntitlement.CREATE)));

            for (InboundActions action : profile.getActions()) {
                action.after(profile, delta, created, result);
            }

            LOG.debug("{} {} successfully created", created.getType(), created.getKey());
        } catch (PropagationException e) {
            // A propagation failure doesn't imply a pull failure.
            // The propagation exception status will be reported into the propagation task execution.
            LOG.error("Could not propagate {} {}",
                    provision.getAnyType(), delta.getUid().getUidValue(), e);
            output = e;
            resultStatus = OpEvent.Outcome.FAILURE;
        } catch (Exception e) {
            throwIgnoreProvisionException(delta, e);

            result.setStatus(ProvisioningReport.Status.FAILURE);
            result.setMessage(ExceptionUtils.getRootCauseMessage(e));
            LOG.error("Could not create {} {} ", provision.getAnyType(), delta.getUid().getUidValue(), e);
            output = e;

            if (profile.getTask().isRemediation()) {
                // set to SUCCESS to let the incremental flow go on in case of errors
                resultStatus = OpEvent.Outcome.SUCCESS;
                createRemediation(null, req, null, result, delta);
            } else {
                resultStatus = OpEvent.Outcome.FAILURE;
            }
        }

        end(Optional.ofNullable(result.getKey()),
                provision.getAnyType(),
                UnmatchingRule.toOp(rule),
                resultStatus,
                null,
                output,
                delta);
        profile.getResults().add(result);
        return resultStatus;
    }

    protected OpEvent.Outcome update(
            final SyncDelta delta,
            final InboundMatch match,
            final Provision provision) throws JobExecutionException {

        if (!profile.getTask().isPerformUpdate()) {
            LOG.debug("PullTask not configured for update");
            end(Optional.empty(),
                    provision.getAnyType(),
                    MatchingRule.toOp(MatchingRule.UPDATE),
                    OpEvent.Outcome.SUCCESS,
                    null,
                    null,
                    delta);
            return OpEvent.Outcome.SUCCESS;
        }

        LOG.debug("About to update {}", match);

        securityChecks(match.getAny(), AnyEntitlement.UPDATE);

        ProvisioningReport result = new ProvisioningReport();
        result.setOperation(ResourceOperation.UPDATE);
        result.setAnyType(provision.getAnyType());
        result.setStatus(ProvisioningReport.Status.SUCCESS);
        result.setKey(match.getAny().getKey());
        result.setUidValue(delta.getUid().getUidValue());

        AnyTO before = getAnyTO(match.getAny());
        if (before == null) {
            result.setStatus(ProvisioningReport.Status.FAILURE);
            result.setMessage("Any '%s(%s)' not found".formatted(provision.getAnyType(), match));
        } else {
            result.setName(getName(before));
        }

        if (profile.isDryRun()) {
            end(Optional.of(result.getKey()),
                    provision.getAnyType(),
                    MatchingRule.toOp(MatchingRule.UPDATE),
                    OpEvent.Outcome.SUCCESS,
                    before,
                    null,
                    delta);
            return OpEvent.Outcome.SUCCESS;
        }

        OpEvent.Outcome resultStatus;
        Object output;
        AnyUR req = null;

        if (before == null) {
            resultStatus = OpEvent.Outcome.FAILURE;
            output = null;
        } else {
            try {
                req = connObjectUtils.getAnyUR(
                        before.getKey(),
                        delta.getObject(),
                        before,
                        profile.getTask(),
                        match.getAny().getType().getKind(),
                        provision);

                for (InboundActions action : profile.getActions()) {
                    action.beforeUpdate(profile, delta, before, req);
                }

                Optional.ofNullable(req.getuManager()).ifPresent(patch -> uManagers.put(
                        before.getKey(),
                        new PendingManager(Optional.ofNullable(patch.getValue()), AnyEntitlement.UPDATE)));
                req.setuManager(null);
                Optional.ofNullable(req.getgManager()).ifPresent(patch -> gManagers.put(
                        before.getKey(),
                        new PendingManager(Optional.ofNullable(patch.getValue()), AnyEntitlement.UPDATE)));
                req.setgManager(null);

                req = doUpdate(before, req, delta, result);
                AnyTO updated = AnyOperations.patch(before, req);

                for (InboundActions action : profile.getActions()) {
                    action.after(profile, delta, updated, result);
                }

                output = updated;
                resultStatus = OpEvent.Outcome.SUCCESS;
                result.setName(getName(updated));

                LOG.debug("{} {} successfully updated", provision.getAnyType(), match);
            } catch (PropagationException e) {
                // A propagation failure doesn't imply a pull failure.
                // The propagation exception status will be reported into the propagation task execution.
                LOG.error("Could not propagate {} {}",
                        provision.getAnyType(), delta.getUid().getUidValue(), e);
                output = e;
                resultStatus = OpEvent.Outcome.FAILURE;
            } catch (Exception e) {
                throwIgnoreProvisionException(delta, e);

                result.setStatus(ProvisioningReport.Status.FAILURE);
                result.setMessage(ExceptionUtils.getRootCauseMessage(e));
                LOG.error("Could not update {} {}",
                        provision.getAnyType(), delta.getUid().getUidValue(), e);
                output = e;

                if (profile.getTask().isRemediation()) {
                    // set to SUCCESS to let the incremental flow go on in case of errors
                    resultStatus = OpEvent.Outcome.SUCCESS;
                    createRemediation(null, null, req, result, delta);
                } else {
                    resultStatus = OpEvent.Outcome.FAILURE;
                }
            }
        }
        end(Optional.of(result.getKey()),
                provision.getAnyType(),
                MatchingRule.toOp(MatchingRule.UPDATE),
                resultStatus,
                before,
                output,
                delta,
                req);

        profile.getResults().add(result);

        return resultStatus;
    }

    protected OpEvent.Outcome deprovision(
            final MatchingRule matchingRule,
            final SyncDelta delta,
            final InboundMatch match,
            final Provision provision)
            throws JobExecutionException {

        if (!profile.getTask().isPerformUpdate()) {
            LOG.debug("PullTask not configured for update");
            end(Optional.empty(),
                    provision.getAnyType(),
                    MatchingRule.toOp(matchingRule),
                    OpEvent.Outcome.SUCCESS,
                    null,
                    null,
                    delta);
            return OpEvent.Outcome.SUCCESS;
        }

        LOG.debug("About to deprovision {}", match);

        securityChecks(match.getAny(), AnyEntitlement.UPDATE);

        ProvisioningReport result = new ProvisioningReport();
        result.setOperation(ResourceOperation.DELETE);
        result.setAnyType(provision.getAnyType());
        result.setStatus(ProvisioningReport.Status.SUCCESS);
        result.setKey(match.getAny().getKey());
        result.setUidValue(delta.getUid().getUidValue());

        AnyTO before = getAnyTO(match.getAny());

        if (before == null) {
            result.setStatus(ProvisioningReport.Status.FAILURE);
            result.setMessage("Any '%s(%s)' not found".formatted(provision.getAnyType(), match));
        }

        OpEvent.Outcome resultStatus = OpEvent.Outcome.SUCCESS;
        if (!profile.isDryRun()) {
            Object output;
            if (before == null) {
                resultStatus = OpEvent.Outcome.FAILURE;
                output = null;
            } else {
                result.setName(getName(before));

                try {
                    if (matchingRule == MatchingRule.UNASSIGN) {
                        for (InboundActions action : profile.getActions()) {
                            action.beforeUnassign(profile, delta, before);
                        }
                    } else if (matchingRule == MatchingRule.DEPROVISION) {
                        for (InboundActions action : profile.getActions()) {
                            action.beforeDeprovision(profile, delta, before);
                        }
                    }

                    PropagationByResource<String> propByRes = new PropagationByResource<>();
                    propByRes.add(ResourceOperation.DELETE, profile.getTask().getResource().getKey());

                    taskExecutor.execute(propagationManager.getDeleteTasks(
                            match.getAny().getType().getKind(),
                            match.getAny().getKey(),
                            propByRes,
                            null,
                            null),
                            false,
                            securityProperties.getAdminUser());

                    if (matchingRule == MatchingRule.UNASSIGN) {
                        AnyUR req = anyUtils().newAnyUR(match.getAny().getKey());
                        req.getResources().add(new StringPatchItem.Builder().
                                operation(PatchOperation.DELETE).
                                value(profile.getTask().getResource().getKey()).build());
                        output = doUpdate(before, req, delta, result);
                    } else {
                        output = getAnyTO(match.getAny());
                    }

                    for (InboundActions action : profile.getActions()) {
                        action.after(profile, delta, AnyTO.class.cast(output), result);
                    }

                    resultStatus = OpEvent.Outcome.SUCCESS;

                    LOG.debug("{} {} successfully updated", provision.getAnyType(), match);
                } catch (PropagationException e) {
                    // A propagation failure doesn't imply a pull failure.
                    // The propagation exception status will be reported into the propagation task execution.
                    LOG.error("Could not propagate {} {}",
                            provision.getAnyType(), delta.getUid().getUidValue(), e);
                    output = e;
                    resultStatus = OpEvent.Outcome.FAILURE;
                } catch (Exception e) {
                    throwIgnoreProvisionException(delta, e);

                    result.setStatus(ProvisioningReport.Status.FAILURE);
                    result.setMessage(ExceptionUtils.getRootCauseMessage(e));
                    LOG.error("Could not update {} {}",
                            provision.getAnyType(), delta.getUid().getUidValue(), e);
                    output = e;
                    resultStatus = OpEvent.Outcome.FAILURE;
                }
            }
            end(Optional.of(result.getKey()),
                    provision.getAnyType(),
                    MatchingRule.toOp(matchingRule),
                    resultStatus,
                    before,
                    output,
                    delta);
        }

        profile.getResults().add(result);

        return resultStatus;
    }

    protected OpEvent.Outcome link(
            final SyncDelta delta,
            final InboundMatch match,
            final Provision provision,
            final boolean unlink)
            throws JobExecutionException {

        if (!profile.getTask().isPerformUpdate()) {
            LOG.debug("PullTask not configured for update");
            end(Optional.empty(),
                    provision.getAnyType(),
                    unlink ? MatchingRule.toOp(MatchingRule.UNLINK) : MatchingRule.toOp(MatchingRule.LINK),
                    OpEvent.Outcome.SUCCESS,
                    null,
                    null,
                    delta);
            return OpEvent.Outcome.SUCCESS;
        }

        LOG.debug("About to " + (unlink ? "un" : "") + "link {}", match);

        securityChecks(match.getAny(), AnyEntitlement.UPDATE);

        ProvisioningReport result = new ProvisioningReport();
        result.setOperation(ResourceOperation.NONE);
        result.setAnyType(provision.getAnyType());
        result.setStatus(ProvisioningReport.Status.SUCCESS);
        result.setKey(match.getAny().getKey());
        result.setUidValue(delta.getUid().getUidValue());

        AnyTO before = getAnyTO(match.getAny());

        if (before == null) {
            result.setStatus(ProvisioningReport.Status.FAILURE);
            result.setMessage("Any '%s(%s)' not found".formatted(provision.getAnyType(), match));
        }

        OpEvent.Outcome resultStatus = OpEvent.Outcome.SUCCESS;
        if (!profile.isDryRun()) {
            Object output;
            AnyUR effectiveReq = null;

            if (before == null) {
                resultStatus = OpEvent.Outcome.FAILURE;
                output = null;
            } else {
                result.setName(getName(before));

                try {
                    if (unlink) {
                        for (InboundActions action : profile.getActions()) {
                            action.beforeUnlink(profile, delta, before);
                        }
                    } else {
                        for (InboundActions action : profile.getActions()) {
                            action.beforeLink(profile, delta, before);
                        }
                    }

                    AnyUR req = anyUtils().newAnyUR(before.getKey());
                    req.getResources().add(new StringPatchItem.Builder().
                            operation(unlink ? PatchOperation.DELETE : PatchOperation.ADD_REPLACE).
                            value(profile.getTask().getResource().getKey()).build());

                    effectiveReq = update(req).getResult();
                    output = AnyOperations.patch(before, effectiveReq);

                    for (InboundActions action : profile.getActions()) {
                        action.after(profile, delta, AnyTO.class.cast(output), result);
                    }

                    resultStatus = OpEvent.Outcome.SUCCESS;

                    LOG.debug("{} {} successfully updated", provision.getAnyType(), match);
                } catch (PropagationException e) {
                    // A propagation failure doesn't imply a pull failure.
                    // The propagation exception status will be reported into the propagation task execution.
                    LOG.error("Could not propagate {} {}",
                            provision.getAnyType(), delta.getUid().getUidValue(), e);
                    output = e;
                    resultStatus = OpEvent.Outcome.FAILURE;
                } catch (Exception e) {
                    throwIgnoreProvisionException(delta, e);

                    result.setStatus(ProvisioningReport.Status.FAILURE);
                    result.setMessage(ExceptionUtils.getRootCauseMessage(e));
                    LOG.error("Could not update {} {}",
                            provision.getAnyType(), delta.getUid().getUidValue(), e);
                    output = e;
                    resultStatus = OpEvent.Outcome.FAILURE;
                }
            }
            end(Optional.of(result.getKey()),
                    provision.getAnyType(),
                    unlink ? MatchingRule.toOp(MatchingRule.UNLINK) : MatchingRule.toOp(MatchingRule.LINK),
                    resultStatus,
                    before,
                    output,
                    delta,
                    effectiveReq);

            profile.getResults().add(result);
        }

        return resultStatus;
    }

    protected OpEvent.Outcome delete(
            final SyncDelta delta,
            final InboundMatch match,
            final Provision provision) {

        if (!profile.getTask().isPerformDelete()) {
            LOG.debug("PullTask not configured for delete");
            end(Optional.empty(),
                    provision.getAnyType(),
                    ResourceOperation.DELETE.name().toLowerCase(),
                    OpEvent.Outcome.SUCCESS,
                    null,
                    null,
                    delta);
            return OpEvent.Outcome.SUCCESS;
        }

        LOG.debug("About to delete {}", match);

        securityChecks(match.getAny(), AnyEntitlement.DELETE);

        OpEvent.Outcome resultStatus = OpEvent.Outcome.SUCCESS;

        ProvisioningReport result = new ProvisioningReport();
        try {
            AnyTO before = getAnyTO(match.getAny());

            result.setKey(match.getAny().getKey());
            result.setName(getName(before));
            result.setOperation(ResourceOperation.DELETE);
            result.setAnyType(provision.getAnyType());
            result.setStatus(ProvisioningReport.Status.SUCCESS);
            result.setUidValue(delta.getUid().getUidValue());

            if (!profile.isDryRun()) {
                for (InboundActions action : profile.getActions()) {
                    action.beforeDelete(profile, delta, before);
                }

                Object output;
                try {
                    provisioningManager().delete(
                            match.getAny().getKey(),
                            Set.of(profile.getTask().getResource().getKey()),
                            true,
                            profile.getExecutor(),
                            profile.getContext());
                    output = null;
                    resultStatus = OpEvent.Outcome.SUCCESS;

                    for (InboundActions action : profile.getActions()) {
                        action.after(profile, delta, before, result);
                    }
                } catch (Exception e) {
                    throwIgnoreProvisionException(delta, e);

                    result.setStatus(ProvisioningReport.Status.FAILURE);
                    result.setMessage(ExceptionUtils.getRootCauseMessage(e));
                    LOG.error("Could not delete {} {}", provision.getAnyType(), match, e);
                    output = e;

                    if (profile.getTask().isRemediation()) {
                        // set to SUCCESS to let the incremental flow go on in case of errors
                        resultStatus = OpEvent.Outcome.SUCCESS;
                        createRemediation(match.getAny().getKey(), null, null, result, delta);
                    }
                }

                end(Optional.of(result.getKey()),
                        provision.getAnyType(),
                        ResourceOperation.DELETE.name().toLowerCase(),
                        resultStatus,
                        before,
                        output,
                        delta);
            }

            profile.getResults().add(result);
        } catch (NotFoundException e) {
            LOG.error("Could not find {} {}", provision.getAnyType(), match, e);
        } catch (DelegatedAdministrationException e) {
            throw e;
        } catch (Exception e) {
            LOG.error("Could not delete {} {}", provision.getAnyType(), match, e);
        }

        return resultStatus;
    }

    protected OpEvent.Outcome ignore(
            final SyncDelta delta,
            final InboundMatch match,
            final Provision provision,
            final boolean matching,
            final String... message) {

        LOG.debug("About to ignore {}", match);

        ProvisioningReport result = new ProvisioningReport();
        result.setKey(Optional.ofNullable(match).map(InboundMatch::getAny).map(Any::getKey).orElse(null));
        result.setName(delta.getObject().getUid().getUidValue());
        result.setOperation(ResourceOperation.NONE);
        result.setAnyType(provision.getAnyType());
        result.setStatus(ProvisioningReport.Status.SUCCESS);
        result.setUidValue(delta.getUid().getUidValue());
        if (message != null && message.length >= 1) {
            result.setMessage(message[0]);
        }

        profile.getResults().add(result);

        end(Optional.ofNullable(result.getKey()),
                provision.getAnyType(),
                matching ? MatchingRule.toOp(MatchingRule.IGNORE) : UnmatchingRule.toOp(UnmatchingRule.IGNORE),
                OpEvent.Outcome.SUCCESS,
                null,
                null,
                delta);

        return OpEvent.Outcome.SUCCESS;
    }

    protected OpEvent.Outcome handleAny(
            final SyncDelta delta,
            final InboundMatch match,
            final AnyTypeKind anyTypeKind,
            final Provision provision) throws JobExecutionException {

        OpEvent.Outcome result = OpEvent.Outcome.SUCCESS;
        switch (delta.getDeltaType()) {
            case CREATE:
            case UPDATE:
            case CREATE_OR_UPDATE:
                if (match.getAny() == null) {
                    switch (profile.getTask().getUnmatchingRule()) {
                        case ASSIGN:
                        case PROVISION:
                            result = provision(profile.getTask().getUnmatchingRule(), delta, anyTypeKind, provision);
                            break;

                        case IGNORE:
                            result = ignore(delta, null, provision, false);
                            break;

                        default:
                        // do nothing
                    }
                } else {
                    switch (profile.getTask().getMatchingRule()) {
                        case UPDATE:
                            result = update(delta, match, provision);
                            break;

                        case DEPROVISION:
                        case UNASSIGN:
                            result = deprovision(profile.getTask().getMatchingRule(), delta, match, provision);
                            break;

                        case LINK:
                            result = link(delta, match, provision, false);
                            break;

                        case UNLINK:
                            result = link(delta, match, provision, true);
                            break;

                        case IGNORE:
                            result = ignore(delta, match, provision, true);
                            break;

                        default:
                        // do nothing
                    }
                }
                break;

            case DELETE:
                // Skip DELETE in case of InboundCorrelationRule.NO_MATCH
                result = match.getAny() == null
                        ? OpEvent.Outcome.SUCCESS : delete(delta, match, provision);
                break;

            default:
        }

        return result;
    }

    protected OpEvent.Outcome handleLinkedAccount(
            final SyncDelta delta,
            final InboundMatch match,
            final Provision provision) throws JobExecutionException {

        // nothing to do in the general case
        LOG.warn("Unexpected linked account found for {}: {}", provision.getAnyType(), match);
        return OpEvent.Outcome.SUCCESS;
    }

    /**
     * Look into SyncDelta and take necessary profile.getActions() (create / update / delete) on any object(s).
     *
     * @param delta returned by the underlying profile.getConnector()
     * @param provision provisioning info
     * @param anyTypeKind any type kind
     * @return if handle was successful or not
     * @throws JobExecutionException in case of pull failure.
     */
    protected OpEvent.Outcome doHandle(
            final SyncDelta delta,
            final Provision provision,
            final AnyTypeKind anyTypeKind) throws JobExecutionException {

        LOG.debug("Process {} for {} as {}",
                delta.getDeltaType(), delta.getUid().getUidValue(), delta.getObject().getObjectClass());

        SyncDelta finalDelta = delta;
        for (InboundActions action : profile.getActions()) {
            finalDelta = action.preprocess(profile, finalDelta);
        }

        LOG.debug("Transformed {} for {} as {}",
                finalDelta.getDeltaType(), finalDelta.getUid().getUidValue(), finalDelta.getObject().getObjectClass());

        try {
            List<InboundMatch> matches = inboundMatcher.match(
                    finalDelta,
                    profile.getTask().getResource(),
                    provision,
                    anyTypeKind);
            LOG.debug("Match(es) found for {} as {}: {}",
                    finalDelta.getUid().getUidValue(), finalDelta.getObject().getObjectClass(), matches);

            if (matches.isEmpty()) {
                LOG.debug("Nothing to do");
                return OpEvent.Outcome.SUCCESS;
            }

            InboundMatch match = matches.getFirst();
            if (matches.size() > 1) {
                switch (profile.getConflictResolutionAction()) {
                    case IGNORE:
                        throw new IgnoreProvisionException("More than one match found for "
                                + finalDelta.getObject().getUid().getUidValue() + ": " + matches);

                    case LASTMATCH:
                        match = matches.getLast();
                        break;

                    case FIRSTMATCH:
                    default:
                }
            }

            // users, groups and any objects
            if (match.getMatchTarget() == MatchType.ANY) {
                return handleAny(
                        finalDelta,
                        match,
                        anyTypeKind,
                        provision);
            }

            // linked accounts
            if (match.getMatchTarget() == MatchType.LINKED_ACCOUNT) {
                return handleLinkedAccount(
                        finalDelta,
                        match,
                        provision);
            }

            LOG.debug("Unsupported match target: {}", match);
        } catch (IllegalStateException | IllegalArgumentException e) {
            LOG.warn(e.getMessage());
        }

        return OpEvent.Outcome.SUCCESS;
    }

    protected void end(
            final Optional<String> key,
            final String anyType,
            final String event,
            final OpEvent.Outcome result,
            final Object before,
            final Object output,
            final SyncDelta delta,
            final Object... furtherInput) {

        key.ifPresent(k -> anyUtils().dao().evict(anyUtils().anyClass(), k));

        String domain = AuthContextUtils.getDomain();
        String resource = profile.getTask().getResource().getKey();

        if (notificationManager.notificationsAvailable(
                domain, OpEvent.CategoryType.PULL, anyType, resource, event)) {

            notificationManager.createTasks(
                    profile.getExecutor(),
                    OpEvent.CategoryType.PULL,
                    anyType,
                    resource,
                    event,
                    result,
                    before,
                    output,
                    delta,
                    furtherInput);
        }

        if (auditManager.auditRequested(
                domain, profile.getExecutor(), OpEvent.CategoryType.PULL, anyType, resource, event)) {

            auditManager.audit(
                    domain,
                    profile.getExecutor(),
                    OpEvent.CategoryType.PULL,
                    anyType,
                    resource,
                    event,
                    result,
                    before,
                    output,
                    delta,
                    furtherInput);
        }
    }

    protected void createRemediationIfNeeded(
            final AnyUR anyUR,
            final SyncDelta delta,
            final ProvisioningReport result) {

        if (ProvisioningReport.Status.FAILURE == result.getStatus() && profile.getTask().isRemediation()) {
            createRemediation(null, null, anyUR, result, delta);
        }
    }

    private void createRemediation(
            final String anyKey,
            final AnyCR anyCR,
            final AnyUR anyUR,
            final ProvisioningReport result,
            final SyncDelta delta) {

        Remediation remediation = entityFactory.newEntity(Remediation.class);

        remediation.setAnyType(anyTypeDAO.findById(result.getAnyType()).
                orElseThrow(() -> new NotFoundException("AnyType " + result.getAnyType())));
        remediation.setOperation(anyUR == null ? ResourceOperation.CREATE : ResourceOperation.UPDATE);
        if (StringUtils.isNotBlank(anyKey)) {
            remediation.setPayload(anyKey);
        } else if (anyCR != null) {
            remediation.setPayload(anyCR);
        } else if (anyUR != null) {
            remediation.setPayload(anyUR);
        }
        remediation.setError(result.getMessage());
        remediation.setInstant(OffsetDateTime.now());
        remediation.setRemoteName(delta.getObject().getName().getNameValue());
        taskDAO.findById(TaskType.PULL, profile.getTask().getKey()).
                map(PullTask.class::cast).ifPresent(remediation::setPullTask);

        remediation = remediationDAO.save(remediation);

        ProvisioningReport remediationResult = new ProvisioningReport();
        remediationResult.setOperation(remediation.getOperation());
        remediationResult.setAnyType(result.getAnyType());
        remediationResult.setStatus(ProvisioningReport.Status.FAILURE);
        remediationResult.setMessage(remediation.getError());
        if (StringUtils.isNotBlank(anyKey)) {
            remediationResult.setKey(anyKey);
        } else if (anyUR != null) {
            remediationResult.setKey(anyUR.getKey());
        }
        remediationResult.setUidValue(delta.getUid().getUidValue());
        remediationResult.setName(remediation.getRemoteName());
        profile.getResults().add(remediationResult);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public void setManagers() {
        uManagers.forEach((anyKey, pending) -> {
            Any any = anyUtils().dao().findById(anyKey).
                    orElseThrow(() -> new NotFoundException(anyUtils().anyTypeKind() + " " + anyKey));

            pending.value().ifPresentOrElse(
                    manager -> inboundMatcher.match(
                            anyTypeDAO.getUser(),
                            manager,
                            profile.getTask().getResource(),
                            profile.getConnector()).
                            ifPresent(match -> {
                                managerSecurityChecks(
                                        any,
                                        pending.operation(),
                                        match.getAny().getKey(),
                                        null);

                                Optional.ofNullable(any.getuManager()).
                                        map(User::getUsername).
                                        ifPresent(accessTokenManager::evict);

                                any.setuManager((User) match.getAny());

                                accessTokenManager.evict(any.getuManager().getUsername());
                            }),
                    () -> {
                        Optional.ofNullable(any.getuManager()).
                                map(User::getUsername).
                                ifPresent(accessTokenManager::evict);

                        any.setuManager(null);
                    });

            anyUtils().dao().save(any);
        });
        gManagers.forEach((anyKey, pending) -> {
            Any any = anyUtils().dao().findById(anyKey).
                    orElseThrow(() -> new NotFoundException(anyUtils().anyTypeKind() + " " + anyKey));

            pending.value().ifPresentOrElse(
                    manager -> inboundMatcher.match(
                            anyTypeDAO.getGroup(),
                            manager,
                            profile.getTask().getResource(),
                            profile.getConnector()).
                            ifPresent(match -> {
                                managerSecurityChecks(
                                        any,
                                        pending.operation(),
                                        null,
                                        match.getAny().getKey());

                                Optional.ofNullable(any.getgManager()).
                                        map(Group::getKey).
                                        ifPresent(accessTokenManager::evictForMembers);

                                any.setgManager((Group) match.getAny());

                                accessTokenManager.evictForMembers(any.getgManager().getKey());
                            }),
                    () -> {
                        Optional.ofNullable(any.getgManager()).
                                map(Group::getKey).
                                ifPresent(accessTokenManager::evictForMembers);

                        any.setgManager(null);
                    });

            anyUtils().dao().save(any);
        });
    }
}
