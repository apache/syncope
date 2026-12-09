--
-- Licensed to the Apache Software Foundation (ASF) under one
-- or more contributor license agreements.  See the NOTICE file
-- distributed with this work for additional information
-- regarding copyright ownership.  The ASF licenses this file
-- to you under the Apache License, Version 2.0 (the
-- "License"); you may not use this file except in compliance
-- with the License.  You may obtain a copy of the License at
-- 
--   http://www.apache.org/licenses/LICENSE-2.0
-- 
-- Unless required by applicable law or agreed to in writing,
-- software distributed under the License is distributed on an
-- "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
-- KIND, either express or implied.  See the License for the
-- specific language governing permissions and limitations
-- under the License.
--


--
-- PostgreSQL database dump
--


-- Dumped from database version 18.7
-- Dumped by pg_dump version 19.0 (Ubuntu 19.0-2.pgdg24.04+1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: accesspolicy; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.accesspolicy (
    id character varying(36) NOT NULL,
    name character varying(255),
    jsonconf text
);


--
-- Name: accesstoken; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.accesstoken (
    id character varying(255) NOT NULL,
    body text,
    expirationtime timestamp with time zone,
    owner character varying(255)
);


--
-- Name: accountpolicy; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.accountpolicy (
    id character varying(36) NOT NULL,
    name character varying(255),
    maxauthenticationattempts integer,
    propagatesuspension integer
);


--
-- Name: accountpolicyrule; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.accountpolicyrule (
    policy_id character varying(36),
    implementation_id character varying(255)
);


--
-- Name: amembership; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.amembership (
    id character varying(36) NOT NULL,
    anyobject_id character varying(36),
    group_id character varying(36)
);


--
-- Name: anyabout; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anyabout (
    id character varying(36) NOT NULL,
    anytype_filter text,
    notification_id character varying(36),
    anytype_id character varying(255)
);


--
-- Name: anyobject; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anyobject (
    id character varying(36) NOT NULL,
    creationcontext character varying(255),
    creationdate timestamp with time zone,
    creator character varying(255),
    lastchangecontext character varying(255),
    lastchangedate timestamp with time zone,
    lastmodifier character varying(255),
    status character varying(255),
    name character varying(255),
    plainattrs jsonb,
    gmanager_id character varying(36),
    realm_id character varying(36),
    umanager_id character varying(36),
    type_id character varying(255)
);


--
-- Name: anyobject_anytypeclass; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anyobject_anytypeclass (
    anyobject_id character varying(36),
    anytypeclass_id character varying(255)
);


--
-- Name: anyobject_externalresource; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anyobject_externalresource (
    anyobject_id character varying(36),
    resource_id character varying(255)
);


--
-- Name: syncopegroup; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopegroup (
    id character varying(36) NOT NULL,
    creationcontext character varying(255),
    creationdate timestamp with time zone,
    creator character varying(255),
    lastchangecontext character varying(255),
    lastchangedate timestamp with time zone,
    lastmodifier character varying(255),
    status character varying(255),
    name character varying(255),
    plainattrs jsonb,
    gmanager_id character varying(36),
    realm_id character varying(36),
    umanager_id character varying(36)
);


--
-- Name: anyobject_search_amembership; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.anyobject_search_amembership AS
 SELECT m.anyobject_id AS any_id,
    g.id AS group_id,
    g.name AS group_name
   FROM public.amembership m,
    public.syncopegroup g
  WHERE ((m.group_id)::text = (g.id)::text);


--
-- Name: arelationship; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.arelationship (
    id character varying(36) NOT NULL,
    left_anyobject_id character varying(36),
    right_anyobject_id character varying(36),
    type_id character varying(255)
);


--
-- Name: anyobject_search_arelationship; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.anyobject_search_arelationship AS
 SELECT left_anyobject_id AS any_id,
    right_anyobject_id AS right_any_id,
    type_id AS type
   FROM public.arelationship m;


--
-- Name: anyobject_search_auxclass; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.anyobject_search_auxclass AS
 SELECT anyobject_id AS any_id,
    anytypeclass_id
   FROM public.anyobject_anytypeclass st;


--
-- Name: syncopegroup_externalresource; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopegroup_externalresource (
    group_id character varying(36),
    resource_id character varying(255)
);


--
-- Name: anyobject_search_group_res; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.anyobject_search_group_res AS
 SELECT m.anyobject_id AS any_id,
    st.resource_id
   FROM public.amembership m,
    public.syncopegroup r,
    public.syncopegroup_externalresource st
  WHERE (((m.group_id)::text = (r.id)::text) AND ((st.group_id)::text = (r.id)::text));


--
-- Name: anyobject_search_resource; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.anyobject_search_resource AS
 SELECT anyobject_id AS any_id,
    resource_id
   FROM public.anyobject_externalresource st;


--
-- Name: anytemplatelivesynctask; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anytemplatelivesynctask (
    id character varying(36) NOT NULL,
    template text,
    livesynctask_id character varying(36),
    anytype_id character varying(255)
);


--
-- Name: anytemplatepulltask; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anytemplatepulltask (
    id character varying(36) NOT NULL,
    template text,
    anytype_id character varying(255),
    pulltask_id character varying(36)
);


--
-- Name: anytemplaterealm; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anytemplaterealm (
    id character varying(36) NOT NULL,
    template text,
    realm_id character varying(36),
    anytype_id character varying(255)
);


--
-- Name: anytype; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anytype (
    id character varying(255) NOT NULL,
    kind character varying(20)
);


--
-- Name: anytype_anytypeclass; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anytype_anytypeclass (
    anytype_id character varying(255),
    anytypeclass_id character varying(255)
);


--
-- Name: anytypeclass; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.anytypeclass (
    id character varying(255) NOT NULL
);


--
-- Name: attrreleasepolicy; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.attrreleasepolicy (
    id character varying(36) NOT NULL,
    name character varying(255),
    arporder integer,
    jsonconf text,
    status integer
);


--
-- Name: attrrepo; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.attrrepo (
    id character varying(255) NOT NULL,
    attrrepoorder integer,
    attrrepostate character varying(20),
    description character varying(255),
    items text,
    jsonconf text
);


--
-- Name: auditconf; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.auditconf (
    id character varying(255) NOT NULL,
    active integer
);


--
-- Name: auditevent; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.auditevent (
    id character varying(36) NOT NULL,
    before_value text,
    inputs text,
    opevent character varying(255),
    output text,
    throwable text,
    event_date timestamp with time zone NOT NULL,
    who character varying(255)
);


--
-- Name: authmodule; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.authmodule (
    id character varying(255) NOT NULL,
    authmoduleorder integer,
    authmodulestate character varying(20),
    description character varying(255),
    items text,
    jsonconf text
);


--
-- Name: authpolicy; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.authpolicy (
    id character varying(36) NOT NULL,
    name character varying(255),
    jsonconf text
);


--
-- Name: authprofile; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.authprofile (
    id character varying(36) NOT NULL,
    googlemfaauthaccounts text,
    googlemfaauthtokens text,
    impersonationaccounts text,
    mfatrusteddevices text,
    owner character varying(255) NOT NULL,
    waconsentdecisions text,
    webauthndevicecredentials text
);


--
-- Name: casspclientapp; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.casspclientapp (
    id character varying(36) NOT NULL,
    clientappid bigint NOT NULL,
    description character varying(255),
    evaluationorder integer,
    informationurl character varying(255),
    logo character varying(255),
    logouttype character varying(20),
    name character varying(255) NOT NULL,
    privacyurl character varying(255),
    properties text,
    theme character varying(255),
    usernameattributeproviderconf text,
    serviceid character varying(255) NOT NULL,
    accesspolicy_id character varying(36),
    attrreleasepolicy_id character varying(36),
    authpolicy_id character varying(36),
    realm_id character varying(36),
    ticketexpirationpolicy_id character varying(36)
);


--
-- Name: confparam; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.confparam (
    id character varying(255) NOT NULL,
    jsonvalue text
);


--
-- Name: conninstance; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.conninstance (
    id character varying(36) NOT NULL,
    bundlename character varying(255),
    capabilities text,
    connrequesttimeout integer,
    connectorname character varying(255),
    displayname character varying(255),
    jsonconf text,
    location character varying(255),
    poolconf character varying(255),
    version character varying(255),
    adminrealm_id character varying(36)
);


--
-- Name: delegation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.delegation (
    id character varying(36) NOT NULL,
    enddate timestamp with time zone,
    startdate timestamp with time zone NOT NULL,
    delegated_id character varying(36),
    delegating_id character varying(36)
);


--
-- Name: delegation_syncoperole; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.delegation_syncoperole (
    jpadelegation_id character varying(36),
    roles_id character varying(255)
);


--
-- Name: derschema; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.derschema (
    id character varying(255) NOT NULL,
    expression character varying(255),
    anytypeclass_id character varying(255)
);


--
-- Name: externalresource; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.externalresource (
    id character varying(255) NOT NULL,
    capabilitiesoverride text,
    createtracelevel character varying(20),
    deletetracelevel character varying(20),
    enforcemandatorycondition integer,
    jsonconf text,
    orgunit text,
    propagationpriority integer,
    provisioningtracelevel character varying(20),
    provisions text,
    updatetracelevel character varying(20),
    accountpolicy_id character varying(36),
    connector_id character varying(36),
    inboundpolicy_id character varying(36),
    passwordpolicy_id character varying(36),
    propagationpolicy_id character varying(36),
    provisionsorter_id character varying(255),
    pushpolicy_id character varying(36)
);


--
-- Name: externalresourcepropaction; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.externalresourcepropaction (
    resource_id character varying(255),
    implementation_id character varying(255)
);


--
-- Name: fiqlquery; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.fiqlquery (
    id character varying(36) NOT NULL,
    fiql character varying(255),
    name character varying(255),
    target character varying(255),
    owner_id character varying(36)
);


--
-- Name: formpropertydef; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.formpropertydef (
    id character varying(36) NOT NULL,
    datepattern character varying(255),
    dropdownfreeform integer,
    dropdownsingleselection integer,
    enumvalues text,
    idx integer,
    labels text,
    mimetype character varying(255),
    name character varying(255),
    readable integer,
    required integer,
    stringregex character varying(255),
    type character varying(20),
    writable integer,
    macrotask_id character varying(36)
);


--
-- Name: grelationship; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.grelationship (
    id character varying(36) NOT NULL,
    group_id character varying(36),
    anyobject_id character varying(36),
    type_id character varying(255)
);


--
-- Name: syncopegroup_anytypeclass; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopegroup_anytypeclass (
    group_id character varying(36),
    anytypeclass_id character varying(255)
);


--
-- Name: group_search_auxclass; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.group_search_auxclass AS
 SELECT group_id AS any_id,
    anytypeclass_id
   FROM public.syncopegroup_anytypeclass st;


--
-- Name: group_search_grelationship; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.group_search_grelationship AS
 SELECT id AS any_id,
    anyobject_id AS right_any_id,
    type_id AS type
   FROM public.grelationship m;


--
-- Name: group_search_resource; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.group_search_resource AS
 SELECT group_id AS any_id,
    resource_id
   FROM public.syncopegroup_externalresource st;


--
-- Name: grouptypeextension; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.grouptypeextension (
    id character varying(36) NOT NULL,
    group_id character varying(36),
    anytype_id character varying(255)
);


--
-- Name: grouptypeextension_class; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.grouptypeextension_class (
    typeextension_id character varying(36),
    anytypeclass_id character varying(255)
);


--
-- Name: implementation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.implementation (
    id character varying(255) NOT NULL,
    body text,
    engine character varying(20) NOT NULL,
    type character varying(255) NOT NULL
);


--
-- Name: inboundcorrelationruleentity; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.inboundcorrelationruleentity (
    id character varying(36) NOT NULL,
    inboundpolicy_id character varying(36),
    anytype_id character varying(255),
    implementation_id character varying(255)
);


--
-- Name: inboundpolicy; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.inboundpolicy (
    id character varying(36) NOT NULL,
    name character varying(255),
    conflictresolutionaction character varying(20)
);


--
-- Name: jobstatus; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.jobstatus (
    id character varying(255) NOT NULL,
    jobstatus character varying(255)
);


--
-- Name: linkedaccount; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.linkedaccount (
    id character varying(36) NOT NULL,
    cipheralgorithm character varying(20),
    connobjectkeyvalue character varying(255),
    password character varying(255),
    plainattrs jsonb,
    suspended integer,
    username character varying(255),
    owner_id character varying(36),
    resource_id character varying(255)
);


--
-- Name: livesynctask; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.livesynctask (
    id character varying(36) NOT NULL,
    active integer,
    cronexpression character varying(255),
    description character varying(255),
    name character varying(255) NOT NULL,
    concurrentsettings text,
    matchingrule character varying(20),
    performcreate integer,
    performdelete integer,
    performupdate integer,
    syncstatus integer,
    unmatchingrule character varying(20),
    remediation integer,
    delaysecondsacrossinvocations integer,
    jobdelegate_id character varying(255),
    resource_id character varying(255),
    destinationrealm_id character varying(36),
    livesyncdeltamapper_id character varying(255)
);


--
-- Name: livesynctaskaction; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.livesynctaskaction (
    task_id character varying(36),
    implementation_id character varying(255)
);


--
-- Name: livesynctaskexec; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.livesynctaskexec (
    id character varying(36) NOT NULL,
    enddate timestamp with time zone,
    executor character varying(255),
    message text,
    startdate timestamp with time zone NOT NULL,
    status character varying(255),
    task_id character varying(36)
);


--
-- Name: macrotask; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.macrotask (
    id character varying(36) NOT NULL,
    active integer,
    cronexpression character varying(255),
    description character varying(255),
    name character varying(255) NOT NULL,
    continueonerror integer,
    saveexecs integer,
    jobdelegate_id character varying(255),
    macroactions_id character varying(255),
    realm_id character varying(36)
);


--
-- Name: macrotaskcommand; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.macrotaskcommand (
    id character varying(36) NOT NULL,
    args text,
    idx integer,
    macrotask_id character varying(36),
    command_id character varying(255)
);


--
-- Name: macrotaskexec; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.macrotaskexec (
    id character varying(36) NOT NULL,
    enddate timestamp with time zone,
    executor character varying(255),
    message text,
    startdate timestamp with time zone NOT NULL,
    status character varying(255),
    task_id character varying(36)
);


--
-- Name: mailtemplate; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.mailtemplate (
    id character varying(255) NOT NULL,
    htmltemplate text,
    texttemplate text
);


--
-- Name: networkservice; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.networkservice (
    id character varying(36) NOT NULL,
    address character varying(255),
    type character varying(20)
);


--
-- Name: notification; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notification (
    id character varying(36) NOT NULL,
    active integer,
    events text,
    recipientattrname character varying(255),
    recipientsfiql character varying(255),
    selfasrecipient integer,
    sender character varying(255),
    staticrecipients text,
    subject character varying(255),
    tracelevel character varying(20),
    recipientsprovider_id character varying(255),
    template_id character varying(255)
);


--
-- Name: notificationtask; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notificationtask (
    id character varying(36) NOT NULL,
    anytypekind character varying(20),
    entitykey character varying(255),
    executed integer,
    htmlbody text,
    recipients text,
    sender character varying(255),
    subject character varying(255),
    textbody text,
    tracelevel character varying(20),
    notification_id character varying(36)
);


--
-- Name: notificationtaskexec; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notificationtaskexec (
    id character varying(36) NOT NULL,
    enddate timestamp with time zone,
    executor character varying(255),
    message text,
    startdate timestamp with time zone NOT NULL,
    status character varying(255),
    task_id character varying(36)
);


--
-- Name: oidcopentity; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.oidcopentity (
    id character varying(36) NOT NULL,
    customscopes text,
    jwks bytea NOT NULL
);


--
-- Name: oidcrpclientapp; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.oidcrpclientapp (
    id character varying(36) NOT NULL,
    clientappid bigint NOT NULL,
    description character varying(255),
    evaluationorder integer,
    informationurl character varying(255),
    logo character varying(255),
    logouttype character varying(20),
    name character varying(255) NOT NULL,
    privacyurl character varying(255),
    properties text,
    theme character varying(255),
    usernameattributeproviderconf text,
    accesstokenmaxactivetokens bigint,
    accesstokenmaxtimetolive character varying(255),
    accesstokentimetokill character varying(255),
    applicationtype character varying(20),
    audience text,
    authorizationcodetimetolive character varying(255),
    bypassapprovalprompt boolean,
    clientid character varying(255) NOT NULL,
    clientsecret character varying(255),
    devicetokentimetokill character varying(255),
    encryptidtoken boolean,
    generaterefreshtoken boolean,
    idtokenencryptionalg character varying(20),
    idtokenencryptionencoding character varying(20),
    idtokenissuer character varying(255),
    idtokensigningalg character varying(20),
    idtokentimetokill character varying(255),
    jwks text,
    jwksuri character varying(255),
    jwtaccesstoken boolean,
    jwtaccesstokensigningalg character varying(20),
    logouturi character varying(255),
    redirecturis text,
    refreshtokenmaxactivetokens bigint,
    refreshtokentimetokill character varying(255),
    renewrefreshtoken boolean,
    scopes text,
    signidtoken boolean,
    subjecttype character varying(20),
    supportedgranttypes text,
    supportedresponsetypes text,
    tokenendpointauthenticationmethod character varying(20),
    tokenexchangeallowedactortokentypes text,
    tokenexchangeallowedaudience text,
    tokenexchangeallowedresources text,
    tokenexchangeallowedtokentypes text,
    tokenexchangerequiredactortokenattributes text,
    userinfoencryptedresponsealg character varying(20),
    userinfoencryptedresponseencoding character varying(20),
    userinfosigningalg character varying(20),
    accesspolicy_id character varying(36),
    attrreleasepolicy_id character varying(36),
    authpolicy_id character varying(36),
    realm_id character varying(36),
    ticketexpirationpolicy_id character varying(36)
);


--
-- Name: passwordmanagement; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.passwordmanagement (
    id character varying(255) NOT NULL,
    description character varying(255),
    enabled boolean,
    jsonconf text
);


--
-- Name: passwordpolicy; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.passwordpolicy (
    id character varying(36) NOT NULL,
    name character varying(255),
    allownullpassword integer,
    historylength integer
);


--
-- Name: passwordpolicyrule; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.passwordpolicyrule (
    policy_id character varying(36),
    implementation_id character varying(255)
);


--
-- Name: plainschema; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.plainschema (
    id character varying(255) NOT NULL,
    cipheralgorithm character varying(20),
    conversionpattern character varying(255),
    enumvalues text,
    mandatorycondition character varying(255),
    mimetype character varying(255),
    multivalue integer,
    readonly integer,
    secretkey character varying(255),
    type character varying(20),
    uniqueconstraint integer,
    anytypeclass_id character varying(255),
    dropdownvalueprovider_id character varying(255),
    validator_id character varying(255)
);


--
-- Name: propagationpolicy; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.propagationpolicy (
    id character varying(36) NOT NULL,
    name character varying(255),
    backoffparams character varying(255),
    backoffstrategy character varying(20),
    fetcharoundprovisioning integer,
    maxattempts integer,
    updatedelta integer
);


--
-- Name: propagationtask; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.propagationtask (
    id character varying(36) NOT NULL,
    anytype character varying(255),
    anytypekind character varying(20),
    connobjectkey character varying(255),
    entitykey character varying(255),
    objectclassname character varying(255),
    oldconnobjectkey character varying(255),
    operation character varying(20),
    propagationdata text,
    resource_id character varying(255)
);


--
-- Name: propagationtaskexec; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.propagationtaskexec (
    id character varying(36) NOT NULL,
    enddate timestamp with time zone,
    executor character varying(255),
    message text,
    startdate timestamp with time zone NOT NULL,
    status character varying(255),
    task_id character varying(36)
);


--
-- Name: pulltask; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pulltask (
    id character varying(36) NOT NULL,
    active integer,
    cronexpression character varying(255),
    description character varying(255),
    name character varying(255) NOT NULL,
    concurrentsettings text,
    matchingrule character varying(20),
    performcreate integer,
    performdelete integer,
    performupdate integer,
    syncstatus integer,
    unmatchingrule character varying(20),
    remediation integer,
    pullmode character varying(23),
    jobdelegate_id character varying(255),
    resource_id character varying(255),
    destinationrealm_id character varying(36),
    reconfilterbuilder_id character varying(255)
);


--
-- Name: pulltaskaction; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pulltaskaction (
    task_id character varying(36),
    implementation_id character varying(255)
);


--
-- Name: pulltaskexec; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pulltaskexec (
    id character varying(36) NOT NULL,
    enddate timestamp with time zone,
    executor character varying(255),
    message text,
    startdate timestamp with time zone NOT NULL,
    status character varying(255),
    task_id character varying(36)
);


--
-- Name: pushcorrelationruleentity; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pushcorrelationruleentity (
    id character varying(36) NOT NULL,
    pushpolicy_id character varying(36),
    anytype_id character varying(255),
    implementation_id character varying(255)
);


--
-- Name: pushpolicy; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pushpolicy (
    id character varying(36) NOT NULL,
    name character varying(255),
    conflictresolutionaction character varying(20)
);


--
-- Name: pushtask; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pushtask (
    id character varying(36) NOT NULL,
    active integer,
    cronexpression character varying(255),
    description character varying(255),
    name character varying(255) NOT NULL,
    concurrentsettings text,
    matchingrule character varying(20),
    performcreate integer,
    performdelete integer,
    performupdate integer,
    syncstatus integer,
    unmatchingrule character varying(20),
    filters text,
    jobdelegate_id character varying(255),
    resource_id character varying(255),
    sourcerealm_id character varying(36)
);


--
-- Name: pushtaskaction; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pushtaskaction (
    task_id character varying(36),
    implementation_id character varying(255)
);


--
-- Name: pushtaskexec; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pushtaskexec (
    id character varying(36) NOT NULL,
    enddate timestamp with time zone,
    executor character varying(255),
    message text,
    startdate timestamp with time zone NOT NULL,
    status character varying(255),
    task_id character varying(36)
);


--
-- Name: realm; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.realm (
    id character varying(36) NOT NULL,
    fullpath character varying(255) NOT NULL,
    name character varying(255),
    plainattrs jsonb,
    accesspolicy_id character varying(36),
    accountpolicy_id character varying(36),
    attrreleasepolicy_id character varying(36),
    authpolicy_id character varying(36),
    parent_id character varying(36),
    passwordpolicy_id character varying(36),
    ticketexpirationpolicy_id character varying(36)
);


--
-- Name: realm_anytypeclass; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.realm_anytypeclass (
    realm_id character varying(36),
    anytypeclass_id character varying(255)
);


--
-- Name: realm_externalresource; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.realm_externalresource (
    realm_id character varying(36),
    resource_id character varying(255)
);


--
-- Name: realmaction; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.realmaction (
    realm_id character varying(36),
    implementation_id character varying(255)
);


--
-- Name: relationshiptype; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.relationshiptype (
    id character varying(255) NOT NULL,
    description character varying(255),
    leftendanytype_id character varying(255),
    rightendanytype_id character varying(255)
);


--
-- Name: relationshiptypeextension; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.relationshiptypeextension (
    id character varying(36) NOT NULL,
    relationshiptype_id character varying(255),
    anytype_id character varying(255)
);


--
-- Name: reltypeextension_class; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.reltypeextension_class (
    typeextension_id character varying(36),
    anytypeclass_id character varying(255)
);


--
-- Name: remediation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.remediation (
    id character varying(36) NOT NULL,
    error text,
    instant timestamp with time zone,
    operation character varying(20),
    payload text,
    remotename character varying(255),
    anytype_id character varying(255),
    pulltask_id character varying(36)
);


--
-- Name: report; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.report (
    id character varying(36) NOT NULL,
    active integer,
    cronexpression character varying(255),
    fileext character varying(255),
    mimetype character varying(255),
    name character varying(255) NOT NULL,
    jobdelegate_id character varying(255)
);


--
-- Name: reportexec; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.reportexec (
    id character varying(36) NOT NULL,
    enddate timestamp with time zone,
    executor character varying(255),
    message text,
    startdate timestamp with time zone NOT NULL,
    status character varying(255),
    execresult bytea,
    report_id character varying(36)
);


--
-- Name: saml2idpentity; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.saml2idpentity (
    id character varying(255) NOT NULL,
    encryptioncertificate bytea,
    encryptionkey bytea,
    metadata bytea NOT NULL,
    signingcertificate bytea,
    signingkey bytea
);


--
-- Name: saml2spclientapp; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.saml2spclientapp (
    id character varying(36) NOT NULL,
    clientappid bigint NOT NULL,
    description character varying(255),
    evaluationorder integer,
    informationurl character varying(255),
    logo character varying(255),
    logouttype character varying(20),
    name character varying(255) NOT NULL,
    privacyurl character varying(255),
    properties text,
    theme character varying(255),
    usernameattributeproviderconf text,
    assertionaudiences text,
    encryptassertions boolean,
    encryptattributes boolean,
    encblalg text,
    encdataalg text,
    enckeyalg text,
    encryptionoptional boolean,
    entityid character varying(255) NOT NULL,
    idp character varying(255),
    logoutresponsebinding character varying(20),
    logoutresponseenable boolean,
    metadatacriteriadirection character varying(20),
    metadatacriteriapattern character varying(255),
    metadatalocation character varying(255) NOT NULL,
    metadatasignaturelocation character varying(255),
    nameidqualifier character varying(255),
    requiresignedroot boolean,
    reqauthncontextclass character varying(255),
    requirednameidformat smallint,
    spnameidqualifier character varying(255),
    signassertions boolean,
    signresponses boolean,
    signingcredentialtype character varying(20),
    sigalgs text,
    sigblalg text,
    sigrefdigestmethod text,
    skewallowance integer,
    skipgeneratingassertionnameid boolean,
    skipgeneauthauthority boolean,
    skipgeneratingnameidqualifier boolean,
    skipgeneratingnameidqualifiers boolean,
    skipgenerespinresponseto boolean,
    skipgeneserprovnameidqualifier boolean,
    skipgenesessionnotonorafter boolean,
    skipgenesubconfaddress boolean,
    skipgenesubjectconfinrespto boolean,
    skipgenesubconfnameid boolean,
    skipgenesubconfnotbefore boolean,
    skipgenesubconfnotonorafter boolean,
    skipgenesubconfrecipient boolean,
    skipgeneratingtransientnameid boolean,
    skipvalidatingauthnrequest boolean,
    subjectlocality character varying(255),
    validatemetadatacertificates boolean,
    accesspolicy_id character varying(36),
    attrreleasepolicy_id character varying(36),
    authpolicy_id character varying(36),
    realm_id character varying(36),
    ticketexpirationpolicy_id character varying(36)
);


--
-- Name: schedtask; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.schedtask (
    id character varying(36) NOT NULL,
    active integer,
    cronexpression character varying(255),
    description character varying(255),
    name character varying(255) NOT NULL,
    jobdelegate_id character varying(255)
);


--
-- Name: schedtaskexec; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.schedtaskexec (
    id character varying(36) NOT NULL,
    enddate timestamp with time zone,
    executor character varying(255),
    message text,
    startdate timestamp with time zone NOT NULL,
    status character varying(255),
    task_id character varying(36)
);


--
-- Name: securityquestion; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.securityquestion (
    id character varying(36) NOT NULL,
    content character varying(255)
);


--
-- Name: sraroute; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sraroute (
    id character varying(36) NOT NULL,
    csrf integer,
    error character varying(255),
    filters text,
    logout integer,
    name character varying(255) NOT NULL,
    postlogout character varying(255),
    predicates text,
    routeorder integer,
    routetype character varying(20),
    target character varying(255)
);


--
-- Name: syncopebatch; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopebatch (
    id character varying(255) NOT NULL,
    expirytime timestamp with time zone,
    results text
);


--
-- Name: syncopedomain; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopedomain (
    id character varying(255) NOT NULL,
    spec text
);


--
-- Name: syncoperole; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncoperole (
    id character varying(255) NOT NULL,
    anylayout text,
    entitlements text
);


--
-- Name: syncoperole_realm; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncoperole_realm (
    role_id character varying(255),
    realm_id character varying(36)
);


--
-- Name: syncopeschema; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopeschema (
    id character varying(255) NOT NULL,
    labels text
);


--
-- Name: syncopeuser; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopeuser (
    id character varying(36) NOT NULL,
    creationcontext character varying(255),
    creationdate timestamp with time zone,
    creator character varying(255),
    lastchangecontext character varying(255),
    lastchangedate timestamp with time zone,
    lastmodifier character varying(255),
    status character varying(255),
    changepwddate timestamp with time zone,
    cipheralgorithm character varying(20),
    failedlogins integer,
    lastlogindate timestamp with time zone,
    mfa text,
    mustchangepassword integer,
    password character varying(255),
    passwordhistory text,
    plainattrs jsonb,
    securityanswer character varying(255),
    suspended integer,
    token text,
    tokenexpiretime timestamp with time zone,
    username character varying(255),
    gmanager_id character varying(36),
    realm_id character varying(36),
    umanager_id character varying(36),
    securityquestion_id character varying(36)
);


--
-- Name: syncopeuser_anytypeclass; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopeuser_anytypeclass (
    user_id character varying(36),
    anytypeclass_id character varying(255)
);


--
-- Name: syncopeuser_externalresource; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopeuser_externalresource (
    user_id character varying(36),
    resource_id character varying(255)
);


--
-- Name: syncopeuser_syncoperole; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.syncopeuser_syncoperole (
    user_id character varying(36),
    role_id character varying(255)
);


--
-- Name: ticketexpirationpolicy; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.ticketexpirationpolicy (
    id character varying(36) NOT NULL,
    name character varying(255),
    jsonconf text
);


--
-- Name: umembership; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.umembership (
    id character varying(36) NOT NULL,
    user_id character varying(36),
    group_id character varying(36)
);


--
-- Name: urelationship; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.urelationship (
    id character varying(36) NOT NULL,
    user_id character varying(36),
    anyobject_id character varying(36),
    type_id character varying(255)
);


--
-- Name: user_search_auxclass; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.user_search_auxclass AS
 SELECT user_id AS any_id,
    anytypeclass_id
   FROM public.syncopeuser_anytypeclass st;


--
-- Name: user_search_group_res; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.user_search_group_res AS
 SELECT m.user_id AS any_id,
    st.resource_id
   FROM public.umembership m,
    public.syncopegroup r,
    public.syncopegroup_externalresource st
  WHERE (((m.group_id)::text = (r.id)::text) AND ((st.group_id)::text = (r.id)::text));


--
-- Name: user_search_resource; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.user_search_resource AS
 SELECT user_id AS any_id,
    resource_id
   FROM public.syncopeuser_externalresource st;


--
-- Name: user_search_role; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.user_search_role AS
 SELECT user_id AS any_id,
    role_id
   FROM public.syncopeuser_syncoperole ss;


--
-- Name: user_search_umembership; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.user_search_umembership AS
 SELECT m.user_id AS any_id,
    g.id AS group_id,
    g.name AS group_name
   FROM public.umembership m,
    public.syncopegroup g
  WHERE ((m.group_id)::text = (g.id)::text);


--
-- Name: user_search_urelationship; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.user_search_urelationship AS
 SELECT user_id AS any_id,
    anyobject_id AS right_any_id,
    type_id AS type
   FROM public.urelationship m;


--
-- Name: waconfigentry; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.waconfigentry (
    id character varying(255) NOT NULL,
    waconfigvalues text
);


--
-- Data for Name: accesspolicy; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.accesspolicy VALUES ('419935c7-deb3-40b3-8a9a-683037e523a2', 'DefaultAccessPolicy', '{"_class":"org.apache.syncope.common.lib.policy.DefaultAccessPolicyConf","order":0,"ssoEnabled":true,"caseInsensitive":true,"enabled":true,"requireAllAttributes":true}');


--
-- Data for Name: accesstoken; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: accountpolicy; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.accountpolicy VALUES ('20ab5a8c-4b0c-432c-b957-f7fb9784d9f7', 'an account policy', 0, 0);
INSERT INTO public.accountpolicy VALUES ('06e2ed52-6966-44aa-a177-a0ca7434201f', 'sample account policy', 3, 0);


--
-- Data for Name: accountpolicyrule; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.accountpolicyrule VALUES ('20ab5a8c-4b0c-432c-b957-f7fb9784d9f7', 'DefaultAccountRuleConf1');
INSERT INTO public.accountpolicyrule VALUES ('06e2ed52-6966-44aa-a177-a0ca7434201f', 'DefaultAccountRuleConf2');


--
-- Data for Name: amembership; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: anyabout; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.anyabout VALUES ('a328f2e6-25e9-4cc1-badf-7425d7be4b39', 'token!=$null', 'e00945b5-1184-4d43-8e45-4318a8dcdfd4', 'USER');
INSERT INTO public.anyabout VALUES ('2e2ee845-2abf-43c6-b543-49243a84e2f1', 'fullname==*o*;fullname==*i*', '9e2b911c-25de-4c77-bcea-b86ed9451050', 'USER');


--
-- Data for Name: anyobject; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.anyobject VALUES ('fc6dbc3a-6c07-4965-8781-921e7401a4a5', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'HP LJ 1300n', '[{"schema": "model", "values": [{"stringValue": "Canon MFC8030"}]}, {"schema": "location", "values": [{"stringValue": "1st floor"}]}]', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL, 'PRINTER');
INSERT INTO public.anyobject VALUES ('8559d14d-58c2-46eb-a2d4-a7d35161e8f8', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'Canon MF 8030cn', '[{"schema": "model", "values": [{"stringValue": "HP Laserjet 1300n"}]}, {"schema": "location", "values": [{"stringValue": "2nd floor"}]}]', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL, 'PRINTER');
INSERT INTO public.anyobject VALUES ('9e1d130c-d6a3-48b1-98b3-182477ed0688', NULL, '2021-04-15 11:45:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'Epson Stylus Color', '[]', NULL, '0679e069-7355-4b20-bd11-a5a0a5453c7c', NULL, 'PRINTER');


--
-- Data for Name: anyobject_anytypeclass; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: anyobject_externalresource; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: anytemplatelivesynctask; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: anytemplatepulltask; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.anytemplatepulltask VALUES ('3a6173a9-8c34-4e37-b3b1-0c2ea385fac0', '{"_class":"org.apache.syncope.common.lib.to.UserTO","creator":null,"creationDate":null,"lastModifier":null,"lastChangeDate":null,"key":null,"type":"USER","realm":null,"status":null,"password":null,"username":null,"lastLoginDate":null,"changePwdDate":null,"failedLogins":null,"securityQuestion":null,"auxClasses":["csv"],"derAttrs":[{"schema":"cn","values":[""]}],"resources":["resource-testdb"],"relationships":[],"memberships":[{"groupKey":"f779c0d4-633b-4be5-8f57-32eb478a3ca5","groupName":null}],"roles":[],"plainAttrs":[{"schema":"ctype","values":["email == ''test8@syncope.apache.org''? ''TYPE_8'': ''TYPE_OTHER''"]}]}', 'USER', 'c41b9b71-9bfa-4f90-89f2-84787def4c5c');
INSERT INTO public.anytemplatepulltask VALUES ('b3772d66-ec06-4133-bf38-b3273845ac5b', '{"_class":"org.apache.syncope.common.lib.to.GroupTO","creator":null,"creationDate":null,"lastModifier":null,"lastChangeDate":null,"key":null,"type":"GROUP","realm":null,"status":null,"name":null,"auxClasses":[],"derAttrs":[],"resources":[],"plainAttrs":[]}', 'GROUP', 'c41b9b71-9bfa-4f90-89f2-84787def4c5c');
INSERT INTO public.anytemplatepulltask VALUES ('6c3f578d-327b-4a7c-8037-6f5ba24eb770', '{"_class":"org.apache.syncope.common.lib.to.UserTO","creator":null,"creationDate":null,"lastModifier":null,"lastChangeDate":null,"key":null,"type":"USER","realm":null,"status":null,"password":null,"username":null,"lastLoginDate":null,"changePwdDate":null,"failedLogins":null,"securityQuestion":null,"auxClasses":[],"derAttrs":[],"resources":[],"relationships":[],"memberships":[],"roles":[],"plainAttrs":[{"schema":"ctype","values":["''type a''"]},{"schema":"userId","values":["''reconciled@syncope.apache.org''"]},{"schema":"fullname","values":["''reconciled fullname''"]},{"schema":"surname","values":["''surname''"]}]}', 'USER', '83f7e85d-9774-43fe-adba-ccd856312994');
INSERT INTO public.anytemplatepulltask VALUES ('45b61137-c7c3-49ee-86e0-9efffa75ae68', '{"_class":"org.apache.syncope.common.lib.to.GroupTO","creator":null,"creationDate":null,"lastModifier":null,"lastChangeDate":null,"key":null,"type":"GROUP","realm":null,"status":null,"name":null,"auxClasses":[],"derAttrs":[],"resources":[],"plainAttrs":[]}', 'GROUP', '83f7e85d-9774-43fe-adba-ccd856312994');
INSERT INTO public.anytemplatepulltask VALUES ('df655a2a-40c0-43b1-a157-3f4988802f58', '{"_class":"org.apache.syncope.common.lib.to.UserTO","creator":null,"creationDate":null,"lastModifier":null,"lastChangeDate":null,"key":null,"type":"USER","realm":"''/'' + title","status":null,"password":null,"username":null,"lastLoginDate":null,"changePwdDate":null,"failedLogins":null,"securityQuestion":null,"auxClasses":["minimal group"],"derAttrs":[],"resources":["resource-ldap"],"roles":[],"relationships":[],"memberships":[],"plainAttrs":[]}', 'USER', '1e419ca4-ea81-4493-a14f-28b90113686d');
INSERT INTO public.anytemplatepulltask VALUES ('fda22ff3-98f3-42e4-a2ae-cd9a28282d57', '{"_class":"org.apache.syncope.common.lib.to.GroupTO","creator":null,"creationDate":null,"lastModifier":null,"lastChangeDate":null,"key":null,"type":"GROUP","realm":null,"status":null,"name":null,"auxClasses":[],"derAttrs":[],"resources":[],"plainAttrs":[{"schema":"show","values":["true"]}]}', 'GROUP', '1e419ca4-ea81-4493-a14f-28b90113686d');
INSERT INTO public.anytemplatepulltask VALUES ('8bc41ba1-cc1d-4ee0-bb43-61cd148b414f', '{"_class":"org.apache.syncope.common.lib.to.UserTO","creator":null,"creationDate":null,"lastModifier":null,"lastChangeDate":null,"key":null,"type":"USER","realm":null,"status":null,"password":null,"username":null,"lastLoginDate":null,"changePwdDate":null,"failedLogins":null,"securityQuestion":null,"auxClasses":[],"derAttrs":[],"resources":["resource-testdb"],"roles":[],"relationships":[],"memberships":[],"plainAttrs":[{"schema":"firstname","values":[""]},{"schema":"userId","values":["''test''"]},{"schema":"fullname","values":["''test''"]},{"schema":"surname","values":["''test''"]}]}', 'USER', '986867e2-993b-430e-8feb-aa9abb4c1dcd');
INSERT INTO public.anytemplatepulltask VALUES ('9af0e343-8a37-42d2-9bc7-6e2e3b103219', '{"_class":"org.apache.syncope.common.lib.to.GroupTO","creator":null,"creationDate":null,"lastModifier":null,"lastChangeDate":null,"key":null,"type":"GROUP","realm":null,"status":null,"name":null,"auxClasses":[],"derAttrs":[],"resources":[],"plainAttrs":[]}', 'GROUP', '986867e2-993b-430e-8feb-aa9abb4c1dcd');


--
-- Data for Name: anytemplaterealm; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: anytype; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.anytype VALUES ('USER', 'USER');
INSERT INTO public.anytype VALUES ('GROUP', 'GROUP');
INSERT INTO public.anytype VALUES ('PRINTER', 'ANY_OBJECT');


--
-- Data for Name: anytype_anytypeclass; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.anytype_anytypeclass VALUES ('USER', 'minimal user');
INSERT INTO public.anytype_anytypeclass VALUES ('USER', 'other');
INSERT INTO public.anytype_anytypeclass VALUES ('GROUP', 'minimal group');
INSERT INTO public.anytype_anytypeclass VALUES ('PRINTER', 'minimal printer');


--
-- Data for Name: anytypeclass; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.anytypeclass VALUES ('generic membership');
INSERT INTO public.anytypeclass VALUES ('minimal user');
INSERT INTO public.anytypeclass VALUES ('other');
INSERT INTO public.anytypeclass VALUES ('minimal group');
INSERT INTO public.anytypeclass VALUES ('minimal printer');
INSERT INTO public.anytypeclass VALUES ('csv');


--
-- Data for Name: arelationship; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.arelationship VALUES ('11a0ec66-b59b-428a-af3d-f856950ff1c5', 'fc6dbc3a-6c07-4965-8781-921e7401a4a5', '8559d14d-58c2-46eb-a2d4-a7d35161e8f8', 'inclusion');


--
-- Data for Name: attrreleasepolicy; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.attrreleasepolicy VALUES ('219935c7-deb3-40b3-8a9a-683037e523a2', 'DenyAttrReleasePolicy', 0, '{"_class":"org.apache.syncope.common.lib.policy.DefaultAttrReleasePolicyConf","releaseAttrs":{},"allowedAttrs":[],"excludedAttrs":[],"includeOnlyAttrs":[],"principalIdAttr":null,"principalAttrRepoConf":{"mergingStrategy":"MULTIVALUED","ignoreResolvedAttributes":false,"expiration":0,"timeUnit":"HOURS","attrRepos":[]}}', NULL);
INSERT INTO public.attrreleasepolicy VALUES ('319935c7-deb3-40b3-8a9a-683037e523a2', 'AllowedAttrReleasePolicy', 0, '{"_class":"org.apache.syncope.common.lib.policy.DefaultAttrReleasePolicyConf","releaseAttrs":{},"allowedAttrs":["cn","givenName","uid"],"excludedAttrs":[],"includeOnlyAttrs":[],"principalIdAttr":null,"principalAttrRepoConf":{"mergingStrategy":"MULTIVALUED","ignoreResolvedAttributes":false,"expiration":0,"timeUnit":"HOURS","attrRepos":[]}}', NULL);


--
-- Data for Name: attrrepo; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.attrrepo VALUES ('DefaultLDAPAttrRepo', NULL, 'ACTIVE', 'LDAP attr repo', NULL, '{"_class":"org.apache.syncope.common.lib.attr.LDAPAttrRepoConf","searchFilter":"cn={user}","subtreeSearch":true,"ldapUrl":"ldap://localhost:1389","bindDn":"uid=admin,ou=system","bindCredential":"secret","baseDn":"ou=People,o=isp","useAllQueryAttributes":true,"queryAttributes":{}}');
INSERT INTO public.attrrepo VALUES ('DefaultJDBCAttrRepo', NULL, 'ACTIVE', 'JDBC attr repo', NULL, '{"_class":"org.apache.syncope.common.lib.attr.JDBCAttrRepoConf","sql":"SELECT * FROM table WHERE name=?","dialect":"org.hibernate.dialect.H2Dialect","driverClass":"org.h2.Driver","url":"jdbc:h2:mem:syncopedb;DB_CLOSE_DELAY=-1","user":"username","password":"password","singleRow":true,"requireAllAttributes":true,"caseCanonicalization":"NONE","queryType":"AND","columnMappings":{},"username":[],"caseInsensitiveQueryAttributes":[],"queryAttributes":{}}');
INSERT INTO public.attrrepo VALUES ('DefaultStubAttrRepo', NULL, 'ACTIVE', 'Stub attr repo', '[{"intAttrName":"attr1","extAttrName":"identifier","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}]', '{"_class":"org.apache.syncope.common.lib.attr.StubAttrRepoConf","attributes":{"attr1":"value1"}}');
INSERT INTO public.attrrepo VALUES ('DefaultSyncopeAttrRepo', NULL, 'ACTIVE', 'Syncope attr repo', NULL, '{"_class":"org.apache.syncope.common.lib.attr.SyncopeAttrRepoConf","domain":"Master","searchFilter":"username=={user}","basicAuthUsername":"admin","basicAuthPassword":"password","headers":{}}');


--
-- Data for Name: auditconf; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.auditconf VALUES ('[LOGIC]:[SyncopeLogic]:[]:[isSelfRegAllowed]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[WA]:[AUTHENTICATION]:[]:[validate]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[WA]:[]:[AuthenticationEvent]:[auth]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[ConnectorLogic]:[]:[create]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[ConnectorLogic]:[]:[update]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[ResourceLogic]:[]:[create]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[ResourceLogic]:[]:[update]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[assign]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[confirmPasswordReset]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[create]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[deprovision]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[link]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[mustChangePassword]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[provision]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[requestPasswordReset]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[selfCreate]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[selfStatus]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[selfUpdate]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[status]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[unassign]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[unlink]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[UserLogic]:[]:[update]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[GroupLogic]:[]:[assign]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[GroupLogic]:[]:[create]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[GroupLogic]:[]:[deprovision]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[GroupLogic]:[]:[provisionMembers]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[GroupLogic]:[]:[unassign]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[GroupLogic]:[]:[unlink]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[GroupLogic]:[]:[update]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[AnyObjectLogic]:[]:[assign]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[AnyObjectLogic]:[]:[create]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[AnyObjectLogic]:[]:[delete]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[AnyObjectLogic]:[]:[deprovision]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[AnyObjectLogic]:[]:[link]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[AnyObjectLogic]:[]:[provision]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[AnyObjectLogic]:[]:[unassign]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[AnyObjectLogic]:[]:[unlink]:[SUCCESS]', 1);
INSERT INTO public.auditconf VALUES ('[LOGIC]:[AnyObjectLogic]:[]:[update]:[SUCCESS]', 1);


--
-- Data for Name: auditevent; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: authmodule; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.authmodule VALUES ('DefaultLDAPAuthModule', NULL, 'ACTIVE', 'LDAP auth module', '[{"intAttrName":"mail","extAttrName":"email","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"givenName","extAttrName":"given_name","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"sn","extAttrName":"family_name","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"cn","extAttrName":"name","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}]', '{"_class":"org.apache.syncope.common.lib.auth.LDAPAuthModuleConf","principalAttributeId":"cn","bindDn": "uid=admin,ou=system", "bindCredential":"secret","ldapUrl":"ldap://localhost:1389","searchFilter":"cn={user}","baseDn":"ou=People,o=isp","subtreeSearch":true}');
INSERT INTO public.authmodule VALUES ('DefaultJDBCAuthModule', NULL, 'ACTIVE', 'JDBC auth module', NULL, '{"_class":"org.apache.syncope.common.lib.auth.JDBCAuthModuleConf","sql":"SELECT * FROM users_table WHERE name=?", "fieldPassword": "password"}');
INSERT INTO public.authmodule VALUES ('DefaultGoogleMfaAuthModule', NULL, 'ACTIVE', 'Google Mfa auth module', NULL, '{"_class":"org.apache.syncope.common.lib.auth.GoogleMfaAuthModuleConf","codeDigits":6,"issuer":"SyncopeTest", "label":"SyncopeTest", "timeStepSize":30, "windowSize":3}');
INSERT INTO public.authmodule VALUES ('DefaultSimpleMfaAuthModule', NULL, 'ACTIVE', 'Simple Mfa auth module', NULL, '{"_class":"org.apache.syncope.common.lib.auth.SimpleMfaAuthModuleConf","tokenLength":6, "timeToKillInSeconds":30}');
INSERT INTO public.authmodule VALUES ('DefaultDuoMfaAuthModule', NULL, 'ACTIVE', 'Duo Mfa auth module', NULL, '{"_class":"org.apache.syncope.common.lib.auth.DuoMfaAuthModuleConf","integrationKey":"DIOXVRZD2UMZ8XXMNFQ5","secretKey":"Q2IU2i8BFNd6VYflZT8Evl6lF7oPlj3PM15BmRU7", "apiHost":"theapi.duosecurity.com"}');
INSERT INTO public.authmodule VALUES ('DefaultOIDCAuthModule', NULL, 'ACTIVE', 'OIDC auth module', NULL, '{"_class":"org.apache.syncope.common.lib.auth.OIDCAuthModuleConf","discoveryUri":"https://localhost:9443/syncope-wa/oidc/.well-known/openid-configuration", "clientId":"client-id", "clientSecret": "client-secret" }');
INSERT INTO public.authmodule VALUES ('DefaultSAML2IdPAuthModule', 0, 'ACTIVE', 'SAML2 IdP auth module', NULL, '{"_class":"org.apache.syncope.common.lib.auth.SAML2IdPAuthModuleConf","keystorePassword":"p@$$word","privateKeyPassword":"p@$$word","identityProviderMetadataPath":"https://localhost:9443/syncope-wa/idp/metadata", "serviceProviderEntityId":"syncope:apache:org"}');
INSERT INTO public.authmodule VALUES ('DefaultJaasAuthModule', NULL, 'ACTIVE', 'Jaas auth module', NULL, '{"_class":"org.apache.syncope.common.lib.auth.JaasAuthModuleConf","realm":"SYNCOPE","kerberosRealmSystemProperty":"sample-value", "loginConfigType": "JavaLoginConfig", "loginConfigurationFile": "file:/etc/jaas/login.conf"}');
INSERT INTO public.authmodule VALUES ('DefaultStaticAuthModule', NULL, 'ACTIVE', 'Static auth module', NULL, '{"_class":"org.apache.syncope.common.lib.auth.StaticAuthModuleConf","users":{"syncope1": "$cynop3"}}');
INSERT INTO public.authmodule VALUES ('DefaultSyncopeAuthModule', NULL, 'ACTIVE', 'Syncope auth module', '[{"intAttrName":"syncopeUserAttr_surname","extAttrName":"family_name","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"syncopeUserAttr_fullname","extAttrName":"name","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"syncopeUserAttr_firstname","extAttrName":"given_name","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"syncopeUserAttr_email","extAttrName":"email","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"memberships","extAttrName":"groups","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}]', '{"_class":"org.apache.syncope.common.lib.auth.SyncopeAuthModuleConf","domain":"Master"}');
INSERT INTO public.authmodule VALUES ('DefaultOAuth20AuthModule', 0, 'ACTIVE', 'OAuth20 auth module', NULL, '{"_class":"org.apache.syncope.common.lib.auth.OAuth20AuthModuleConf","clientName":"oauth20","clientId":"OAUTH20","clientSecret":"secret","enabled":true,"customParams":{},"tokenUrl":"https://localhost/oauth2/token","responseType":"code","scope":"oauth test","userIdAttribute":"username","authUrl":"https://localhost/oauth2/auth","profileUrl":"https://localhost/oauth2/profile","withState":false,"profileVerb":"POST"}');


--
-- Data for Name: authpolicy; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.authpolicy VALUES ('659b9906-4b6e-4bc0-aca0-6809dff346d4', 'MyDefaultAuthPolicyConf', '{"_class":"org.apache.syncope.common.lib.policy.DefaultAuthPolicyConf","authModules":["LdapAuthenticationTest"]}');
INSERT INTO public.authpolicy VALUES ('b912a0d4-a890-416f-9ab8-84ab077eb028', 'DefaultAuthPolicy', '{"_class":"org.apache.syncope.common.lib.policy.DefaultAuthPolicyConf","authModules":["LdapAuthenticationTest"]}');


--
-- Data for Name: authprofile; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: casspclientapp; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: confparam; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.confparam VALUES ('password.cipher.algorithm', '"SHA1"');
INSERT INTO public.confparam VALUES ('notificationjob.cronExpression', '"0/20 * * * * ?"');
INSERT INTO public.confparam VALUES ('notification.maxRetries', '3');
INSERT INTO public.confparam VALUES ('token.length', '256');
INSERT INTO public.confparam VALUES ('token.expireTime', '60');
INSERT INTO public.confparam VALUES ('selfRegistration.allowed', 'true');
INSERT INTO public.confparam VALUES ('passwordReset.allowed', 'true');
INSERT INTO public.confparam VALUES ('passwordReset.securityQuestion', 'true');
INSERT INTO public.confparam VALUES ('mfa.enabled', 'false');
INSERT INTO public.confparam VALUES ('authentication.attributes', '["username","userId"]');
INSERT INTO public.confparam VALUES ('authentication.statuses', '["created","active"]');
INSERT INTO public.confparam VALUES ('log.lastlogindate', 'true');
INSERT INTO public.confparam VALUES ('jwt.lifetime.minutes', '120');
INSERT INTO public.confparam VALUES ('connector.conf.history.size', '10');
INSERT INTO public.confparam VALUES ('resource.conf.history.size', '10');


--
-- Data for Name: conninstance; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.conninstance VALUES ('413bf072-678a-41d3-9d20-8c453b3a39d1', 'net.tirasa.connid.bundles.missing', NULL, NULL, 'net.tirasa.connid.bundles.missing.MissingConnector', 'Errored', '[]', 'file:/tmp/opencode/syncope-4_1/fit/core-reference/target/bundles/', NULL, 'none', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.conninstance VALUES ('88a7a819-dab5-46b4-9b90-0b9769eabdb8', 'net.tirasa.connid.bundles.soap', '["CREATE","UPDATE","DELETE","SEARCH"]', NULL, 'net.tirasa.connid.bundles.soap.WebServiceConnector', 'ConnInstance100', '[{"schema":{"name":"endpoint","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["http://localhost:9080/syncope-fit-build-tools/cxf/soap/provisioning"]},{"schema":{"name":"servicename","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["net.tirasa.connid.bundles.soap.provisioning.interfaces.Provisioning"]}]', 'file:/tmp/opencode/syncope-4_1/fit/core-reference/target/bundles/', NULL, '1.5.0', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.conninstance VALUES ('5aa5b8be-7521-481a-9651-c557aea078c1', 'net.tirasa.connid.bundles.db', '["AUTHENTICATE","CREATE","UPDATE","DELETE","SEARCH","SYNC"]', NULL, 'net.tirasa.connid.bundles.db.table.DatabaseTableConnector', 'H2', '[{"schema":{"name":"disabledStatusValue","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["false"]},{"schema":{"name":"user","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["sa"]},{"schema":{"name":"keyColumn","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["id"]},{"schema":{"name":"retrievePassword","displayName":null,"helpMessage":null,"type":"boolean","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["true"]},{"schema":{"name":"cipherAlgorithm","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["SHA1"]},{"schema":{"name":"enabledStatusValue","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["true"]},{"schema":{"name":"passwordColumn","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["password"]},{"schema":{"name":"jdbcDriver","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["org.h2.Driver"]},{"schema":{"name":"defaultStatusValue","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["true"]},{"schema":{"name":"table","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["test"]},{"schema":{"name":"password","displayName":null,"helpMessage":null,"type":"org.identityconnectors.common.security.GuardedString","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["sa"]},{"schema":{"name":"statusColumn","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["status"]},{"schema":{"name":"jdbcUrlTemplate","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["jdbc:h2:tcp://localhost:9092/mem:testdb;DB_CLOSE_DELAY=-1"]}]', 'connid://testconnectorserver@localhost:4554', NULL, '2.4.2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.conninstance VALUES ('5ffbb4ac-a8c3-4b44-b699-11b398a1ba08', 'net.tirasa.connid.bundles.soap', '["CREATE","UPDATE","DELETE","SEARCH"]', 10, 'net.tirasa.connid.bundles.soap.WebServiceConnector', 'ConnInstance102', '[{"schema":{"name":"servicename","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["net.tirasa.connid.bundles.soap.provisioning.interfaces.Provisioning"]},{"schema":{"name":"endpoint","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":true,"values":["http://localhost:9080/syncope-fit-build-tools/cxf/soap/provisioning"]}]', 'file:/tmp/opencode/syncope-4_1/fit/core-reference/target/bundles/', NULL, '1.5.0', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.conninstance VALUES ('fcf9f2b0-f7d6-42c9-84a6-61b28255a42b', 'net.tirasa.connid.bundles.soap', NULL, NULL, 'net.tirasa.connid.bundles.soap.WebServiceConnector', 'ConnInstance103', '[{"schema":{"name":"endpoint","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["http://localhost:9080/syncope-fit-build-tools/cxf/soap/provisioning"]},{"schema":{"name":"servicename","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["net.tirasa.connid.bundles.soap.provisioning.interfaces.Provisioning"]}]', 'file:/tmp/opencode/syncope-4_1/fit/core-reference/target/bundles/', NULL, '1.5.0', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.conninstance VALUES ('6c2acf1b-b052-46f0-8c56-7a8ad6905edf', 'net.tirasa.connid.bundles.csvdir', '["CREATE","UPDATE","DELETE","SEARCH","SYNC"]', NULL, 'net.tirasa.connid.bundles.csvdir.CSVDirConnector', 'CSVDir', '[{"schema":{"name":"fields","displayName":"fields","helpMessage":"Column names separated by comma","type":"[Ljava.lang.String;","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["id","name","surname","email","password","theirgroup","membership","status","deleted"]},{"schema":{"name":"keyColumnNames","displayName":"Key column name","helpMessage":"Name of the column used to identify user uniquely","type":"[Ljava.lang.String;","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["name","surname"]},{"schema":{"name":"deleteColumnName","displayName":"Delete column name","helpMessage":"Name of the column used to specify users to be deleted","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["deleted"]},{"schema":{"name":"passwordColumnName","displayName":"Password column name","helpMessage":"Name of the column used to specify user password","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["password"]},{"schema":{"name":"keyseparator","displayName":"Key separator","helpMessage":"Character used to separate keys in a multi-key scenario","type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":[","]},{"schema":{"name":"ignoreHeader","displayName":"Ignore header","helpMessage":"Specify it first line file must be ignored","type":"java.lang.Boolean","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":[false]},{"schema":{"name":"fieldDelimiter","displayName":"fieldDelimiter","helpMessage":"fieldDelimiter","type":"char","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":[","]},{"schema":{"name":"quotationRequired","displayName":"Value quotation required","helpMessage":"Specify if value quotation is required","type":"java.lang.Boolean","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":[false]},{"schema":{"name":"statusColumn","displayName":"statusColumn","helpMessage":"Status column","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["status"]},{"schema":{"name":"sourcePath","displayName":"Source path","helpMessage":"Absolute path of a directory where are located CSV files to be processed","type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-csvdir"]},{"schema":{"name":"fileMask","displayName":"File mask","helpMessage":"Regular expression describing files to be processed","type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["test.csv"]}]', 'file:/tmp/opencode/syncope-4_1/fit/core-reference/target/bundles/', NULL, '0.8.10', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.conninstance VALUES ('74141a3b-0762-4720-a4aa-fc3e374ef3ef', 'net.tirasa.connid.bundles.ldap', '["CREATE","UPDATE","UPDATE_DELTA","DELETE","SEARCH"]', NULL, 'net.tirasa.connid.bundles.ldap.LdapConnector', 'TestLDAP', '[{"schema":{"name":"host","type":"java.lang.String","required":true,"order":1,"confidential":false,"defaultValues":[]},"values":["localhost"],"overridable":false},{"schema":{"name":"port","type":"int","required":false,"order":2,"confidential":false,"defaultValues":[389]},"values":[1389],"overridable":false},{"schema":{"name":"ssl","type":"boolean","required":false,"order":3,"confidential":false,"defaultValues":[false]},"values":["false"],"overridable":false},{"schema":{"name":"failover","type":"[Ljava.lang.String;","required":false,"order":4,"confidential":false,"defaultValues":[]},"values":[],"overridable":false},{"schema":{"name":"principal","type":"java.lang.String","required":false,"order":5,"confidential":false,"defaultValues":[]},"values":["uid=admin,ou=system"],"overridable":false},{"schema":{"name":"credentials","type":"org.identityconnectors.common.security.GuardedString","required":false,"order":6,"confidential":true,"defaultValues":[]},"values":["secret"],"overridable":false},{"schema":{"name":"baseContexts","type":"[Ljava.lang.String;","required":true,"order":7,"confidential":false,"defaultValues":[]},"values":["ou=people,o=isp","ou=groups,o=isp"],"overridable":true},{"schema":{"name":"passwordAttribute","type":"java.lang.String","required":false,"order":8,"confidential":false,"defaultValues":["userPassword"]},"values":["userpassword"],"overridable":false},{"schema":{"name":"accountObjectClasses","type":"[Ljava.lang.String;","required":false,"order":9,"confidential":false,"defaultValues":["top","person","organizationalPerson","inetOrgPerson"]},"values":["inetOrgPerson"],"overridable":false},{"schema":{"name":"accountUserNameAttributes","type":"[Ljava.lang.String;","required":false,"order":10,"confidential":false,"defaultValues":["uid","cn"]},"values":["uid"],"overridable":false},{"schema":{"name":"accountSearchFilter","type":"java.lang.String","required":false,"order":11,"confidential":false,"defaultValues":[]},"values":["uid=*"],"overridable":false},{"schema":{"name":"groupObjectClasses","type":"[Ljava.lang.String;","required":false,"order":12,"confidential":false,"defaultValues":["top","groupOfUniqueNames"]},"values":[],"overridable":false},{"schema":{"name":"groupNameAttributes","type":"[Ljava.lang.String;","required":false,"order":13,"confidential":false,"defaultValues":["cn"]},"values":["cn"],"overridable":false},{"schema":{"name":"groupMemberAttribute","type":"java.lang.String","required":false,"order":14,"confidential":false,"defaultValues":["uniqueMember"]},"values":[],"overridable":false},{"schema":{"name":"maintainLdapGroupMembership","type":"boolean","required":false,"order":15,"confidential":false,"defaultValues":[false]},"values":["true"],"overridable":false},{"schema":{"name":"maintainPosixGroupMembership","type":"boolean","required":false,"order":16,"confidential":false,"defaultValues":[false]},"values":["false"],"overridable":false},{"schema":{"name":"addPrincipalToNewGroups","type":"boolean","required":false,"order":17,"confidential":false,"defaultValues":[false]},"values":["true"],"overridable":false},{"schema":{"name":"passwordHashAlgorithm","type":"java.lang.String","required":false,"order":18,"confidential":false,"defaultValues":[]},"values":["SHA"],"overridable":false},{"schema":{"name":"respectResourcePasswordPolicyChangeAfterReset","type":"boolean","required":false,"order":19,"confidential":false,"defaultValues":[false]},"values":["false"],"overridable":false},{"schema":{"name":"useVlvControls","type":"boolean","required":false,"order":20,"confidential":false,"defaultValues":[false]},"values":[],"overridable":false},{"schema":{"name":"vlvSortAttribute","type":"java.lang.String","required":false,"order":21,"confidential":false,"defaultValues":["uid"]},"values":[],"overridable":false},{"schema":{"name":"uidAttribute","type":"java.lang.String","required":false,"order":22,"confidential":false,"defaultValues":["entryUUID"]},"values":["cn"],"overridable":true},{"schema":{"name":"gidAttribute","type":"java.lang.String","required":false,"order":23,"confidential":false,"defaultValues":["entryUUID"]},"values":["cn"],"overridable":true},{"schema":{"name":"readSchema","type":"boolean","required":false,"order":23,"confidential":false,"defaultValues":[true]},"values":["true"],"overridable":false},{"schema":{"name":"baseContextsToSynchronize","type":"[Ljava.lang.String;","required":false,"order":24,"confidential":false,"defaultValues":[]},"values":["ou=people,o=isp","ou=groups,o=isp"],"overridable":false},{"schema":{"name":"objectClassesToSynchronize","type":"[Ljava.lang.String;","required":false,"order":25,"confidential":false,"defaultValues":["inetOrgPerson"]},"values":["inetOrgPerson","groupOfUniqueNames"],"overridable":false},{"schema":{"name":"attributesToSynchronize","type":"[Ljava.lang.String;","required":false,"order":26,"confidential":false,"defaultValues":[]},"values":[],"overridable":false},{"schema":{"name":"modifiersNamesToFilterOut","type":"[Ljava.lang.String;","required":false,"order":27,"confidential":false,"defaultValues":[]},"values":[],"overridable":false},{"schema":{"name":"accountSynchronizationFilter","type":"java.lang.String","required":false,"order":28,"confidential":false,"defaultValues":[]},"values":[],"overridable":false},{"schema":{"name":"changeLogBlockSize","type":"int","required":false,"order":29,"confidential":false,"defaultValues":[100]},"values":[100],"overridable":false},{"schema":{"name":"changeNumberAttribute","type":"java.lang.String","required":false,"order":30,"confidential":false,"defaultValues":["changeNumber"]},"values":["changeNumber"],"overridable":false},{"schema":{"name":"filterWithOrInsteadOfAnd","type":"boolean","required":false,"order":31,"confidential":false,"defaultValues":[false]},"values":["false"],"overridable":false},{"schema":{"name":"removeLogEntryObjectClassFromFilter","type":"boolean","required":false,"order":32,"confidential":false,"defaultValues":[true]},"values":["false"],"overridable":false},{"schema":{"name":"synchronizePasswords","type":"boolean","required":false,"order":33,"confidential":false,"defaultValues":[false]},"values":["false"],"overridable":false},{"schema":{"name":"passwordAttributeToSynchronize","type":"java.lang.String","required":false,"order":34,"confidential":false,"defaultValues":[]},"values":[],"overridable":false},{"schema":{"name":"passwordDecryptionKey","type":"org.identityconnectors.common.security.GuardedByteArray","required":false,"order":35,"confidential":true,"defaultValues":[]},"values":[],"overridable":false},{"schema":{"name":"passwordDecryptionInitializationVector","type":"org.identityconnectors.common.security.GuardedByteArray","required":false,"order":36,"confidential":true,"defaultValues":[]},"values":[],"overridable":false},{"schema":{"name":"statusManagementClass","type":"java.lang.String","required":false,"order":37,"confidential":false,"defaultValues":[]},"values":["net.tirasa.connid.bundles.ldap.commons.AttributeStatusManagement"],"overridable":false},{"schema":{"name":"retrievePasswordsWithSearch","type":"boolean","required":false,"order":38,"confidential":false,"defaultValues":[false]},"values":[],"overridable":false},{"schema":{"name":"dnAttribute","type":"java.lang.String","required":false,"order":39,"confidential":false,"defaultValues":["entryDN"]},"values":[],"overridable":false},{"schema":{"name":"groupSearchFilter","type":"java.lang.String","required":false,"order":40,"confidential":false,"defaultValues":[]},"values":[],"overridable":false},{"schema":{"name":"readTimeout","type":"long","required":false,"order":41,"confidential":false,"defaultValues":[0]},"values":[],"overridable":false},{"schema":{"name":"connectTimeout","type":"long","required":false,"order":42,"confidential":false,"defaultValues":[0]},"values":[],"overridable":false}]', 'file:/tmp/opencode/syncope-4_1/fit/core-reference/target/bundles/', NULL, '1.5.11', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.conninstance VALUES ('a28abd9b-9f4a-4ef6-a7a8-d19ad2a8f29d', 'net.tirasa.connid.bundles.db', '["CREATE","UPDATE","SYNC","SEARCH"]', NULL, 'net.tirasa.connid.bundles.db.table.DatabaseTableConnector', 'H2-test2', '[{"schema":{"name":"disabledStatusValue","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["false"]},{"schema":{"name":"user","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["sa"]},{"schema":{"name":"keyColumn","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["id"]},{"schema":{"name":"cipherAlgorithm","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["SHA1"]},{"schema":{"name":"enabledStatusValue","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["true"]},{"schema":{"name":"passwordColumn","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["password"]},{"schema":{"name":"jdbcDriver","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["org.h2.Driver"]},{"schema":{"name":"retrievePassword","displayName":null,"helpMessage":null,"type":"java.lang.Boolean","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["true"]},{"schema":{"name":"defaultStatusValue","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["true"]},{"schema":{"name":"password","displayName":null,"helpMessage":null,"type":"org.identityconnectors.common.security.GuardedString","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["sa"]},{"schema":{"name":"statusColumn","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["status"]},{"schema":{"name":"jdbcUrlTemplate","displayName":null,"helpMessage":null,"type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["jdbc:h2:tcp://localhost:9092/mem:testdb;DB_CLOSE_DELAY=-1"]},{"schema":{"name":"table","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":false,"values":["test2"]}]', 'connid://testconnectorserver@localhost:4554', NULL, '2.4.2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.conninstance VALUES ('be24b061-019d-4e3e-baf0-0a6d0a45cb9c', 'net.tirasa.connid.bundles.db', '["CREATE","UPDATE","DELETE","SEARCH"]', NULL, 'net.tirasa.connid.bundles.db.table.DatabaseTableConnector', 'H2-testpull', '[{"schema":{"name":"changeLogColumn","displayName":"Change Log Column (Sync)","helpMessage":"=<b>Change Log Column</b><br>The change log column store the latest change time. Providing this value the Pull capabilities are activated.","type":"java.lang.String","required":false,"order":21,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"nativeTimestamps","displayName":"Native Timestamps ","helpMessage":"<b>Native Timestamps</b><br>Select to retrieve Timestamp data type of the columns in java.sql.Timestamp format from the database table.","type":"boolean","required":false,"order":18,"confidential":false,"defaultValues":null},"overridable":false,"values":["false"]},{"schema":{"name":"cipherAlgorithm","displayName":"Password cipher algorithm (defaults to CLEARTEXT)","helpMessage":"Cipher algorithm used to encode password before to store it onto the database table.\nSpecify one of the values among CLEARTEXT,AES, MD5, SHA1, SHA256 or a custom implementation identified by its class name.","type":"java.lang.String","required":false,"order":24,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"enabledStatusValue","displayName":"Enabled Status Value","helpMessage":"<b>Enabled Status Value</b><br>Enter the value for enabled status.","type":"java.lang.String","required":false,"order":12,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"retrievePassword","displayName":"Retrieve password","helpMessage":"Specify if password must be retrieved by default.","type":"boolean","required":true,"order":27,"confidential":false,"defaultValues":null},"overridable":false,"values":["false"]},{"schema":{"name":"datasource","displayName":"Datasource Path","helpMessage":"<b>JDBC Data Source Name/Path</b><br>Enter the JDBC Data Source Name/Path to connect to the Oracle server. If specified, connector will only try to connect using Datasource and ignore other resource parameters specified.<br>the example value is: <CODE>jdbc/SampleDataSourceName</CODE>","type":"java.lang.String","required":false,"order":22,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"allNative","displayName":"All native","helpMessage":"<b>All native</b><br>Select to retrieve all data type of the columns in a native format from the database table.","type":"boolean","required":false,"order":19,"confidential":false,"defaultValues":null},"overridable":false,"values":["false"]},{"schema":{"name":"user","displayName":"User","helpMessage":"<b>User</b><br>Enter the name of the mandatory Database user with permission to account table.","type":"java.lang.String","required":false,"order":4,"confidential":false,"defaultValues":null},"overridable":false,"values":["sa"]},{"schema":{"name":"pwdEncodeToLowerCase","displayName":"Force password encoding to lower case","helpMessage":"Force password encoding to lower case.","type":"boolean","required":false,"order":26,"confidential":false,"defaultValues":null},"overridable":false,"values":["false"]},{"schema":{"name":"jdbcUrlTemplate","displayName":"JDBC Connection URL","helpMessage":"<b>JDBC Connection URL</b><br>Specify the JDBC Driver Connection URL.<br> Oracle template is jdbc:oracle:thin:@[host]:[port(1521)]:[DB].<br>  MySQL template is jdbc:mysql://[host]:[port(3306)]/[db], for more info, read the JDBC driver documentation.<br>Could be empty if datasource is provided.","type":"java.lang.String","required":false,"order":15,"confidential":false,"defaultValues":null},"overridable":false,"values":["jdbc:h2:tcp://localhost:9092/mem:testdb;DB_CLOSE_DELAY=-1"]},{"schema":{"name":"keyColumn","displayName":"Key Column","helpMessage":"<b>Key Column</b><br>This mandatory column value will be used as the unique identifier for rows in the table.<br>","type":"java.lang.String","required":true,"order":8,"confidential":false,"defaultValues":null},"overridable":false,"values":["id"]},{"schema":{"name":"validConnectionQuery","displayName":"Validate Connection Query","helpMessage":"<b>Validate Connection Query</b><br>There can be specified the check connection alive query. If empty, default implementation will test it using the switch on/off the autocommit. Some select 1 from dummy table could be more efficient.","type":"java.lang.String","required":false,"order":20,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"rethrowAllSQLExceptions","displayName":"Rethrow all SQLExceptions","helpMessage":"If this is not checked, SQL statements which throw SQLExceptions with a 0 ErrorCode will be have the exception caught and suppressed. Check it to have exceptions with 0 ErrorCodes rethrown.","type":"boolean","required":false,"order":17,"confidential":false,"defaultValues":null},"overridable":false,"values":["false"]},{"schema":{"name":"passwordColumn","displayName":"Password Column","helpMessage":"<b>Password Column</b><br>Enter the name of the column in the table that will hold the password values. If empty, no validation on resource and passwords are activated.","type":"java.lang.String","required":false,"order":9,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"jndiProperties","displayName":"Initial JNDI Properties","helpMessage":"<b>Initial JNDI Properties</b><br>Could be empty or enter the JDBC JNDI Initial context factory, context provider in a format: key = value.","type":"[Ljava.lang.String;","required":false,"order":23,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"password","displayName":"User Password","helpMessage":"<b>User Password</b><br>Enter a user account that has permission to access accounts table.","type":"org.identityconnectors.common.security.GuardedString","required":false,"order":5,"confidential":true,"defaultValues":null},"overridable":false,"values":["sa"]},{"schema":{"name":"host","displayName":"Host","helpMessage":"<b>Host</b><br>Enter the name of the host where the database is running.","type":"java.lang.String","required":false,"order":2,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"port","displayName":"Port","helpMessage":"<b>TCP Port</b><br>Enter the port number the database server is listening on.","type":"java.lang.String","required":false,"order":3,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"statusColumn","displayName":"Status Column","helpMessage":"<b>Status Column</b><br>Enter the name of the column in the table that will hold the status values. If empty enabled and disabled operation wont be performed.","type":"java.lang.String","required":false,"order":10,"confidential":false,"defaultValues":null},"overridable":false,"values":["status"]},{"schema":{"name":"pwdEncodeToUpperCase","displayName":"Force password encoding to upper case","helpMessage":"Force password encoding to upper case.","type":"boolean","required":false,"order":25,"confidential":false,"defaultValues":null},"overridable":false,"values":["false"]},{"schema":{"name":"enableEmptyString","displayName":"Enable writing empty string","helpMessage":"<b>Enable writing empty string</b><br>Select to enable support for writing an empty strings, instead of a NULL value, in character based columns defined as not-null in the table schema. This option does not influence the way strings are written for Oracle based tables. By default empty strings are written as a NULL value.","type":"boolean","required":false,"order":16,"confidential":false,"defaultValues":null},"overridable":false,"values":["false"]},{"schema":{"name":"database","displayName":"Database","helpMessage":"<b>Database</b><br>Enter the name of the database on the database server that contains the table.","type":"java.lang.String","required":false,"order":6,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"defaultStatusValue","displayName":"Default Status Value","helpMessage":"<b>Default Status Value</b><br>Enter the value for status in case of status not specified.","type":"java.lang.String","required":false,"order":13,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"table","displayName":"Table","helpMessage":"<b>Table</b><br>Enter the name of the table in the database that contains the accounts.","type":"java.lang.String","required":true,"order":7,"confidential":false,"defaultValues":null},"overridable":false,"values":["testpull"]},{"schema":{"name":"disabledStatusValue","displayName":"Disabled Status Value","helpMessage":"<b>Disabled Status Value</b><br>Enter the value for disabled status.","type":"java.lang.String","required":false,"order":11,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"jdbcDriver","displayName":"JDBC Driver","helpMessage":"<b>JDBC Driver</b><br>Specify the JDBC Driver class name. Oracle is oracle.jdbc.driver.OracleDriver. MySQL is org.gjt.mm.mysql.Driver.<br>Could be empty if datasource is provided.","type":"java.lang.String","required":false,"order":14,"confidential":false,"defaultValues":null},"overridable":false,"values":["org.h2.Driver"]},{"schema":{"name":"quoting","displayName":"Name Quoting","helpMessage":"<b>Name Quoting</b><br>Select whether database column names for this resource should be quoted, and the quoting characters. By default, database column names are not quoted (None). For other selections (Single, Double, Back, or Brackets), column names will appear between single quotes, double quotes, back quotes, or brackets in the SQL generated to access the database.","type":"java.lang.String","required":false,"order":1,"confidential":false,"defaultValues":null},"overridable":false,"values":[]},{"schema":{"name":"cipherKey","displayName":"Password cipher key","helpMessage":"Specify key in case of reversible algorithm.","type":"java.lang.String","required":false,"order":25,"confidential":false,"defaultValues":null},"overridable":false,"values":[]}]', 'connid://testconnectorserver@localhost:4554', NULL, '2.4.2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.conninstance VALUES ('a6d017fd-a705-4507-bb7c-6ab6a6745997', 'net.tirasa.connid.bundles.db', '["CREATE","UPDATE","UPDATE_DELTA","DELETE","SEARCH","SYNC"]', NULL, 'net.tirasa.connid.bundles.db.scriptedsql.ScriptedSQLConnector', 'Scripted SQL', '[{"schema":{"name":"updateScriptFileName","displayName":"updateScriptFileName","helpMessage":"updateScriptFileName","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/scriptedsql/UpdateScript.groovy"]},{"schema":{"name":"testScript","displayName":"testScript","helpMessage":"testScript","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"host","displayName":"Host","helpMessage":"<b>Host</b><br/>Enter the name of the host where the database is running.","type":"java.lang.String","required":false,"order":2,"confidential":false,"defaultValues":["localhost"]},"overridable":false},{"schema":{"name":"port","displayName":"Port","helpMessage":"<b>TCP Port</b><br/>Enter the port number the database server is listening on.","type":"java.lang.String","required":false,"order":3,"confidential":false,"defaultValues":["3306"]},"overridable":false},{"schema":{"name":"database","displayName":"Database","helpMessage":"<b>Database</b><br/>Enter the name of the database on the database server that contains the table.","type":"java.lang.String","required":false,"order":6,"confidential":false,"defaultValues":[""]},"overridable":false},{"schema":{"name":"createScript","displayName":"createScript","helpMessage":"createScript","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"jdbcUrlTemplate","displayName":"JDBC Connection URL","helpMessage":"<b>JDBC Connection URL</b><br/>Specify the JDBC Driver Connection URL.<br/> Oracle template is jdbc:oracle:thin:@[host]:[port(1521)]:[DB].<br/>  MySQL template is jdbc:mysql://[host]:[port(3306)]/[db], for more info, read the JDBC driver documentation.<br/>Could be empty if datasource is provided.","type":"java.lang.String","required":false,"order":11,"confidential":false,"defaultValues":["jdbc:mysql://%h:%p/%d"]},"overridable":false,"values":["jdbc:h2:tcp://localhost:9092/mem:testdb;DB_CLOSE_DELAY=-1"]},{"schema":{"name":"jndiProperties","displayName":"Initial JNDI Properties","helpMessage":"<b>Initial JNDI Properties</b><br/>Could be empty or enter the JDBC JNDI Initial context factory, context provider in a format: key = value.","type":"[Ljava.lang.String;","required":false,"order":21,"confidential":false,"defaultValues":[]},"overridable":false,"values":[]},{"schema":{"name":"enableEmptyString","displayName":"Enable writing empty string","helpMessage":"<b>Enable writing empty string</b><br/>Select to enable support for writing an empty strings, instead of a NULL value, in character based columns defined as not-null in the table schema. This option does not influence the way strings are written for Oracle based tables. By default empty strings are written as a NULL value.","type":"boolean","required":false,"order":12,"confidential":false,"defaultValues":[false]},"overridable":false,"values":["false"]},{"schema":{"name":"allNative","displayName":"All native","helpMessage":"<b>All native</b><br/>Select to retrieve all data type of the columns in a native format from the database table.","type":"boolean","required":false,"order":16,"confidential":false,"defaultValues":[false]},"overridable":false,"values":[false]},{"schema":{"name":"password","displayName":"User Password","helpMessage":"<b>User Password</b><br/>Enter a user account that has permission to access accounts table.","type":"org.identityconnectors.common.security.GuardedString","required":false,"order":5,"confidential":true,"defaultValues":[]},"overridable":false,"values":["sa"]},{"schema":{"name":"validConnectionQuery","displayName":"Validate Connection Query","helpMessage":"<b>Validate Connection Query</b><br/>There can be specified the check connection alive query. If empty, default implementation will test it using the switch on/off the autocommit. Some select 1 from dummy table could be more efficient.","type":"java.lang.String","required":false,"order":17,"confidential":false,"defaultValues":[]},"overridable":false,"values":[]},{"schema":{"name":"reloadScriptOnExecution","displayName":"reloadScriptOnExecution","helpMessage":"reloadScriptOnExecution","type":"boolean","required":false,"order":0,"confidential":false,"defaultValues":[false]},"overridable":false,"values":["true"]},{"schema":{"name":"schemaScriptFileName","displayName":"schemaScriptFileName","helpMessage":"schemaScriptFileName","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[]},"overridable":true,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/scriptedsql/SchemaScript.groovy"]},{"schema":{"name":"jdbcDriver","displayName":"JDBC Driver","helpMessage":"<b>JDBC Driver</b><br/>Specify the JDBC Driver class name. Oracle is oracle.jdbc.driver.OracleDriver. MySQL is org.gjt.mm.mysql.Driver.<br/>Could be empty if datasource is provided.","type":"java.lang.String","required":false,"order":10,"confidential":false,"defaultValues":["com.mysql.jdbc.Driver"]},"overridable":false,"values":["org.h2.Driver"]},{"schema":{"name":"testScriptFileName","displayName":"testScriptFileName","helpMessage":"testScriptFileName","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[]},"overridable":true,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/scriptedsql/TestScript.groovy"]},{"schema":{"name":"quoting","displayName":"Name Quoting","helpMessage":"<b>Name Quoting</b><br/>Select whether database column names for this resource should be quoted, and the quoting characters. By default, database column names are not quoted (None). For other selections (Single, Double, Back, or Brackets), column names will appear between single quotes, double quotes, back quotes, or brackets in the SQL generated to access the database.","type":"java.lang.String","required":false,"order":-1,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"createScriptFileName","displayName":"createScriptFileName","helpMessage":"createScriptFileName","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/scriptedsql/CreateScript.groovy"]},{"schema":{"name":"clearTextPasswordToScript","displayName":"clearTextPasswordToScript","helpMessage":"clearTextPasswordToScript","type":"boolean","required":false,"order":0,"confidential":false,"defaultValues":[true]},"overridable":false,"values":["false"]},{"schema":{"name":"nativeTimestamps","displayName":"Native Timestamps","helpMessage":"<b>Native Timestamps</b><br/>Select to retrieve Timestamp data type of the columns in java.sql.Timestamp format from the database table.","type":"boolean","required":false,"order":15,"confidential":false,"defaultValues":[false]},"overridable":false,"values":[false]},{"schema":{"name":"syncScript","displayName":"syncScript","helpMessage":"syncScript","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"autoCommit","displayName":"autoCommit","helpMessage":"autoCommit","type":"boolean","required":false,"order":0,"confidential":false,"defaultValues":[true]},"overridable":false,"values":[true]},{"schema":{"name":"scriptingLanguage","displayName":"scriptingLanguage","helpMessage":"scriptingLanguage","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":["GROOVY"]},"overridable":false,"values":["GROOVY"]},{"schema":{"name":"datasource","displayName":"Datasource Path","helpMessage":"<b>JDBC Data Source Name/Path</b><br/>Enter the JDBC Data Source Name/Path to connect to the Oracle server. If specified, connector will only try to connect using Datasource and ignore other resource parameters specified.<br/>the example value is: <CODE>jdbc/SampleDataSourceName</CODE>","type":"java.lang.String","required":false,"order":20,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"deleteScript","displayName":"deleteScript","helpMessage":"deleteScript","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"rethrowAllSQLExceptions","displayName":"Rethrow all SQLExceptions","helpMessage":"If this is not checked, SQL statements which throw SQLExceptions with a 0 ErrorCode will be have the exception caught and suppressed. Check it to have exceptions with 0 ErrorCodes rethrown.","type":"boolean","required":false,"order":14,"confidential":false,"defaultValues":[true]},"overridable":false,"values":[true]},{"schema":{"name":"syncScriptFileName","displayName":"syncScriptFileName","helpMessage":"syncScriptFileName","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[]},"overridable":true,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/scriptedsql/SyncScript.groovy"]},{"schema":{"name":"updateScript","displayName":"updateScript","helpMessage":"updateScript","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"user","displayName":"User","helpMessage":"<b>User</b><br/>Enter the name of the mandatory Database user with permission to account table.","type":"java.lang.String","required":false,"order":4,"confidential":false,"defaultValues":[""]},"overridable":false,"values":["sa"]},{"schema":{"name":"deleteScriptFileName","displayName":"deleteScriptFileName","helpMessage":"deleteScriptFileName","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/scriptedsql/DeleteScript.groovy"]},{"schema":{"name":"searchScriptFileName","displayName":"searchScriptFileName","helpMessage":"searchScriptFileName","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[]},"overridable":true,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/scriptedsql/SearchScript.groovy"]},{"schema":{"name":"searchScript","displayName":"searchScript","helpMessage":"searchScript","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]}]', 'connid://testconnectorserver@localhost:4554', NULL, '2.4.2', '0679e069-7355-4b20-bd11-a5a0a5453c7c');
INSERT INTO public.conninstance VALUES ('44c02549-19c3-483c-8025-4919c3283c37', 'net.tirasa.connid.bundles.rest', '["AUTHENTICATE","CREATE","UPDATE","DELETE","SEARCH","SYNC"]', NULL, 'net.tirasa.connid.bundles.rest.RESTConnector', 'REST', '[{"schema":{"name":"authenticateScript","displayName":"authenticateScript","helpMessage":"authenticateScript","type":"java.lang.String","required":false,"order":6,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"contentType","displayName":"contentType","helpMessage":"contentType","type":"java.lang.String","required":true,"order":-1,"confidential":false,"defaultValues":["application/json"]},"overridable":false,"values":["application/json"]},{"schema":{"name":"resolveUsernameScriptFileName","displayName":"resolveUsernameScriptFileName","helpMessage":"resolveUsernameScriptFileName","type":"java.lang.String","required":false,"order":15,"confidential":false,"defaultValues":[]},"overridable":false,"values":[]},{"schema":{"name":"createScriptFileName","displayName":"createScriptFileName","helpMessage":"createScriptFileName","type":"java.lang.String","required":false,"order":10,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/rest/CreateScript.groovy"]},{"schema":{"name":"username","displayName":"username","helpMessage":"username","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":[]},"overridable":false,"values":[]},{"schema":{"name":"updateScript","displayName":"updateScript","helpMessage":"updateScript","type":"java.lang.String","required":false,"order":4,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"searchScript","displayName":"searchScript","helpMessage":"searchScript","type":"java.lang.String","required":false,"order":6,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"clearTextPasswordToScript","displayName":"clearTextPasswordToScript","helpMessage":"clearTextPasswordToScript","type":"boolean","required":false,"order":1,"confidential":false,"defaultValues":[true]},"overridable":false,"values":[true]},{"schema":{"name":"syncScript","displayName":"syncScript","helpMessage":"syncScript","type":"java.lang.String","required":false,"order":7,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"deleteScriptFileName","displayName":"deleteScriptFileName","helpMessage":"deleteScriptFileName","type":"java.lang.String","required":false,"order":12,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/rest/DeleteScript.groovy"]},{"schema":{"name":"resolveUsernameScript","displayName":"resolveUsernameScript","helpMessage":"resolveUsernameScript","type":"java.lang.String","required":false,"order":6,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"searchScriptFileName","displayName":"searchScriptFileName","helpMessage":"searchScriptFileName","type":"java.lang.String","required":false,"order":13,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/rest/SearchScript.groovy"]},{"schema":{"name":"syncScriptFileName","displayName":"syncScriptFileName","helpMessage":"syncScriptFileName","type":"java.lang.String","required":false,"order":16,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/rest/SyncScript.groovy"]},{"schema":{"name":"schemaScriptFileName","displayName":"schemaScriptFileName","helpMessage":"schemaScriptFileName","type":"java.lang.String","required":false,"order":17,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/rest/SchemaScript.groovy"]},{"schema":{"name":"password","displayName":"password","helpMessage":"password","type":"org.identityconnectors.common.security.GuardedString","required":false,"order":1,"confidential":true,"defaultValues":[]},"overridable":false,"values":[]},{"schema":{"name":"updateScriptFileName","displayName":"updateScriptFileName","helpMessage":"updateScriptFileName","type":"java.lang.String","required":false,"order":11,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/rest/UpdateScript.groovy"]},{"schema":{"name":"testScriptFileName","displayName":"testScriptFileName","helpMessage":"testScriptFileName","type":"java.lang.String","required":false,"order":18,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/rest/TestScript.groovy"]},{"schema":{"name":"accept","displayName":"accept","helpMessage":"accept","type":"java.lang.String","required":true,"order":-2,"confidential":false,"defaultValues":["application/json"]},"overridable":false,"values":["application/json"]},{"schema":{"name":"baseAddress","displayName":"baseAddress","helpMessage":"baseAddress","type":"java.lang.String","required":true,"order":-3,"confidential":false,"defaultValues":[]},"overridable":false,"values":["http://localhost:9080/syncope-fit-build-tools/cxf/rest"]},{"schema":{"name":"authenticateScriptFileName","displayName":"authenticateScriptFileName","helpMessage":"authenticateScriptFileName","type":"java.lang.String","required":false,"order":14,"confidential":false,"defaultValues":[]},"overridable":false,"values":["/tmp/opencode/syncope-4_1/fit/core-reference/target/test-classes/rest/AuthenticateScript.groovy"]},{"schema":{"name":"deleteScript","displayName":"deleteScript","helpMessage":"deleteScript","type":"java.lang.String","required":false,"order":5,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"schemaScript","displayName":"schemaScript","helpMessage":"schemaScript","type":"java.lang.String","required":false,"order":8,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"createScript","displayName":"createScript","helpMessage":"createScript","type":"java.lang.String","required":false,"order":3,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"scriptingLanguage","displayName":"scriptingLanguage","helpMessage":"scriptingLanguage","type":"java.lang.String","required":false,"order":0,"confidential":false,"defaultValues":["GROOVY"]},"overridable":false,"values":["GROOVY"]},{"schema":{"name":"testScript","displayName":"testScript","helpMessage":"testScript","type":"java.lang.String","required":false,"order":9,"confidential":false,"defaultValues":[""]},"overridable":false,"values":[]},{"schema":{"name":"reloadScriptOnExecution","displayName":"reloadScriptOnExecution","helpMessage":"reloadScriptOnExecution","type":"boolean","required":false,"order":2,"confidential":false,"defaultValues":[false]},"overridable":false,"values":[false]}]', 'connid://testconnectorserver@localhost:4554', NULL, '1.1.2', '0679e069-7355-4b20-bd11-a5a0a5453c7c');
INSERT INTO public.conninstance VALUES ('01938bdf-7ac6-7149-a103-3ec9e74cc824', 'net.tirasa.connid.bundles.kafka', '["DELETE","LIVE_SYNC","CREATE","UPDATE"]', NULL, 'net.tirasa.connid.bundles.kafka.KafkaConnector', 'Kafka', '[{"schema":{"name":"bootstrapServers","displayName":"Bootstrap servers","helpMessage":"A list of host/port pairs used to establish the initial connection to the Kafka cluster","type":"java.lang.String","required":true,"order":1,"confidential":false,"defaultValues":[]},"values":["localhost:19092"],"overridable":false},{"schema":{"name":"clientId","displayName":"Client id","helpMessage":"Client id for subscription","type":"java.lang.String","required":true,"order":2,"confidential":false,"defaultValues":[]},"values":["syncope"],"overridable":false},{"schema":{"name":"consumerGroupId","displayName":"Consumer Group id","helpMessage":"A unique string that identifies the consumer group this consumer belongs to.","type":"java.lang.String","required":true,"order":3,"confidential":false,"defaultValues":[]},"values":["syncope"],"overridable":false},{"schema":{"name":"autoOffsetReset","displayName":"Auto offset reset","helpMessage":"What to do when there is no initial offset in Kafka or if the current offset does not exist any more on the server (e.g. because that data has been deleted); defaults to earliest in order to make sure the producer sent all messages before the consumer starts.","type":"java.lang.String","required":true,"order":4,"confidential":false,"defaultValues":["earliest"]},"values":["earliest"],"overridable":false},{"schema":{"name":"valueSerializerClassName","displayName":"Value serializer class","helpMessage":"Serializer class for value that implements the org.apache.kafka.common.serialization.Serializer interface. Defaults to net.tirasa.connid.bundles.kafka.serialization.SyncDeltaSerializer","type":"java.lang.String","required":true,"order":5,"confidential":false,"defaultValues":["net.tirasa.connid.bundles.kafka.serialization.SyncDeltaSerializer"]},"values":["net.tirasa.connid.bundles.kafka.serialization.SyncDeltaSerializer"],"overridable":false},{"schema":{"name":"valueDeserializerClassName","displayName":"Value deserializer class","helpMessage":"Deserializer class for value that implements the org.apache.kafka.common.serialization.Deserializer interface. Defaults to org.apache.kafka.common.serialization.StringDeserializer","type":"java.lang.String","required":true,"order":6,"confidential":false,"defaultValues":["org.apache.kafka.common.serialization.StringDeserializer"]},"values":["org.apache.kafka.common.serialization.StringDeserializer"],"overridable":false},{"schema":{"name":"accountTopic","displayName":"Topic to publish to and being subscribed to for object class __ACCOUNT__","helpMessage":"A topic is similar to a folder in a filesystem, and the events are the files in that folder.","type":"java.lang.String","required":false,"order":7,"confidential":false,"defaultValues":["__ACCOUNT__"]},"values":["account-provisioning"],"overridable":false},{"schema":{"name":"groupTopic","displayName":"Topic to publish to and being subscribed to for object class __GROUP__","helpMessage":"A topic is similar to a folder in a filesystem, and the events are the files in that folder.","type":"java.lang.String","required":false,"order":8,"confidential":false,"defaultValues":["__GROUP__"]},"values":["group-provisioning"],"overridable":false},{"schema":{"name":"allTopic","displayName":"Topic to publish to and being subscribed to for object class __ALL__","helpMessage":"A topic is similar to a folder in a filesystem, and the events are the files in that folder.","type":"java.lang.String","required":false,"order":9,"confidential":false,"defaultValues":["__ALL__"]},"values":["__ALL__"],"overridable":false},{"schema":{"name":"consumerPollMillis","displayName":"The maximum number of milliseconds to block while polling","helpMessage":"Polling returns immediately if there are records available or if the position advances past control records; otherwise, it will await the passed timeout: if the timeout expires, an empty record set will be returned.","type":"long","required":false,"order":10,"confidential":false,"defaultValues":[100]},"values":["5000"],"overridable":false}]', 'file:/tmp/opencode/syncope-4_1/fit/core-reference/target/bundles/', '{"maxObjects":5,"minIdle":2,"maxIdle":3,"maxWait":10,"minEvictableIdleTimeMillis":5}', '1.0.0', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');


--
-- Data for Name: delegation; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: delegation_syncoperole; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: derschema; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.derschema VALUES ('csvuserid', 'firstname + '','' + surname', 'csv');
INSERT INTO public.derschema VALUES ('cn', 'surname + '', '' + firstname', 'minimal user');
INSERT INTO public.derschema VALUES ('noschema', 'surname + '', '' + notfound', 'other');
INSERT INTO public.derschema VALUES ('info', 'username + '' - '' + creationDate + ''['' + failedLogins + '']''', 'minimal user');
INSERT INTO public.derschema VALUES ('rderiveddata', 'rderived_sx + ''-'' + rderived_dx', 'minimal group');
INSERT INTO public.derschema VALUES ('displayProperty', 'icon + '': '' + show', 'minimal group');
INSERT INTO public.derschema VALUES ('rderToBePropagated', 'rderived_sx + ''-'' + rderived_dx', 'minimal group');
INSERT INTO public.derschema VALUES ('rderivedschema', 'rderived_sx + ''-'' + rderived_dx', 'minimal group');
INSERT INTO public.derschema VALUES ('mderiveddata', 'mderived_sx + ''-'' + mderived_dx', NULL);
INSERT INTO public.derschema VALUES ('mderToBePropagated', 'mderived_sx + ''-'' + mderived_dx', 'generic membership');


--
-- Data for Name: externalresource; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.externalresource VALUES ('ws-target-resource-1', NULL, 'ALL', 'ALL', 0, NULL, NULL, 1, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"username","extAttrName":"userId","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"email","extAttrName":"email","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"surname","extAttrName":"surname","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"password","extAttrName":"__PASSWORD__","connObjectKey":false,"password":true,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"surname","extAttrName":"fullname","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"ctype","extAttrName":"type","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"firstname","extAttrName":"name","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"NONE","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"username","extAttrName":"userId","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '88a7a819-dab5-46b4-9b90-0b9769eabdb8', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-2', NULL, 'FAILURES', 'NONE', 1, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"password","extAttrName":"__PASSWORD__","connObjectKey":false,"password":true,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"ctype","extAttrName":"type","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"surname","extAttrName":"surname","connObjectKey":false,"password":false,"mandatoryCondition":"type == ''F''","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"cn","extAttrName":"fullname","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '88a7a819-dab5-46b4-9b90-0b9769eabdb8', '9454b0d7-2610-400a-be82-fc23cf553dd6', NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-timeout', NULL, 'FAILURES', 'NONE', 1, '[{"schema":{"name":"endpoint","displayName":null,"helpMessage":null,"type":"java.lang.String","required":true,"order":0,"confidential":false,"defaultValues":null},"overridable":true,"values":["http://localhost:9080/syncope-fit-build-tools/services/provisioning"]}]', NULL, 1, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '5ffbb4ac-a8c3-4b44-b699-11b398a1ba08', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-list-mappings-1', NULL, 'ALL', 'ALL', 0, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"email","extAttrName":"email","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"surname","extAttrName":"surname","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"email","extAttrName":"email","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '88a7a819-dab5-46b4-9b90-0b9769eabdb8', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-list-mappings-2', NULL, 'ALL', 'ALL', 1, NULL, NULL, NULL, 'ALL', NULL, 'ALL', NULL, '88a7a819-dab5-46b4-9b90-0b9769eabdb8', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-delete', NULL, 'ALL', 'ALL', 0, NULL, NULL, 2, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"username","extAttrName":"userId","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"username","extAttrName":"userId","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '5ffbb4ac-a8c3-4b44-b699-11b398a1ba08', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-update', NULL, 'ALL', 'ALL', 1, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"email","extAttrName":"email","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"userId","extAttrName":"userId","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"fullname","extAttrName":"test3","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"userId","extAttrName":"userId","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '88a7a819-dab5-46b4-9b90-0b9769eabdb8', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('resource-testdb', NULL, 'ALL', 'ALL', 1, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"username","extAttrName":"ID","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"password","extAttrName":"__PASSWORD__","connObjectKey":false,"password":true,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"username","extAttrName":"ID","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', '20ab5a8c-4b0c-432c-b957-f7fb9784d9f7', '5aa5b8be-7521-481a-9651-c557aea078c1', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-nopropagation4', NULL, 'ALL', 'ALL', 1, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, 'fcf9f2b0-f7d6-42c9-84a6-61b28255a42b', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('resource-testdb2', NULL, 'ALL', 'ALL', 1, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"username","extAttrName":"ID","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"password","extAttrName":"__PASSWORD__","connObjectKey":false,"password":true,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"username","extAttrName":"ID","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, 'a28abd9b-9f4a-4ef6-a7a8-d19ad2a8f29d', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('resource-csv', NULL, 'ALL', 'ALL', 0, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":["csv","generic membership","minimal group"],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"username","extAttrName":"id","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"fullname","extAttrName":"id","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"password","extAttrName":"__PASSWORD__","connObjectKey":false,"password":true,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"firstname","extAttrName":"name","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"surname","extAttrName":"surname","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"userId","extAttrName":"email","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"PULL","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"email","extAttrName":"email","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"PULL","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"csvuserid","extAttrName":"__NAME__","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"groups[root].rderToBePropagated","extAttrName":"theirgroup","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"csvuserid","extAttrName":"__NAME__","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '6c2acf1b-b052-46f0-8c56-7a8ad6905edf', '880f8553-069b-4aed-9930-2cd53873f544', NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-update-resetsynctoken', NULL, 'ALL', 'ALL', 1, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":"{\"value\":null}","ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"userId","extAttrName":"userId","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"fullname","extAttrName":"__PASSWORD__","connObjectKey":false,"password":true,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"userId","extAttrName":"userId","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '88a7a819-dab5-46b4-9b90-0b9769eabdb8', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('resource-ldap', NULL, 'ALL', 'ALL', 1, NULL, NULL, 1, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":["generic membership","minimal group"],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":"''uid='' + username + '',ou=people,o=isp''","items":[{"intAttrName":"username","extAttrName":"cn","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"password","extAttrName":"__PASSWORD__","connObjectKey":false,"password":true,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"surname","extAttrName":"sn","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"fullname","extAttrName":"cn","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"email","extAttrName":"mail","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"title","extAttrName":"title","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"postalAddress","extAttrName":"postalAddress","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"userId","extAttrName":"mail","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"obscure","extAttrName":"registeredAddress","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"photo","extAttrName":"jpegPhoto","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"username","extAttrName":"cn","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}},{"anyType":"GROUP","objectClass":"__GROUP__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":"''cn='' + name + '',ou=groups,o=isp''","items":[{"intAttrName":"name","extAttrName":"cn","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"uManager","extAttrName":"owner","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"title","extAttrName":"description","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"name","extAttrName":"cn","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '74141a3b-0762-4720-a4aa-fc3e374ef3ef', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('resource-ldap-orgunit', NULL, 'ALL', 'ALL', 1, '[{"schema":{"name":"uidAttribute","displayName":"Uid Attribute","helpMessage":"The name of the LDAP attribute which is mapped to the Uid attribute. Default is \"entryUUID\".","type":"java.lang.String","required":false,"order":21,"confidential":false,"defaultValues":["entryUUID"]},"overridable":true,"values":["l"]},{"schema":{"name":"baseContexts","displayName":"Base Contexts","helpMessage":"One or more starting points in the LDAP tree that will be used when searching the tree. Searches are performed when discovering users from the LDAP server or when looking for the groups of which a user is a member.","type":"[Ljava.lang.String;","required":true,"order":7,"confidential":false,"defaultValues":[]},"overridable":true,"values":["o=isp"]}]', '{"objectClass":"organizationalUnit","syncToken":null,"ignoreCaseMatch":false,"connObjectLink":"syncope:fullPath2Dn(fullPath, ''ou'') + '',o=isp''","items":[{"intAttrName":"fullPath","extAttrName":"l","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"name","extAttrName":"ou","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"ctype","extAttrName":"description","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"fullpath","extAttrName":"l","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}', 1, 'ALL', NULL, 'ALL', NULL, '74141a3b-0762-4720-a4aa-fc3e374ef3ef', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-nopropagation', NULL, 'ALL', 'ALL', 1, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, 'fcf9f2b0-f7d6-42c9-84a6-61b28255a42b', NULL, '986d1236-3ac5-4a19-810c-5ab21d79cba1', NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-nopropagation2', NULL, 'ALL', 'ALL', 1, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, 'fcf9f2b0-f7d6-42c9-84a6-61b28255a42b', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('ws-target-resource-nopropagation3', NULL, 'ALL', 'ALL', 1, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"PROPAGATION","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, 'fcf9f2b0-f7d6-42c9-84a6-61b28255a42b', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('resource-db-pull', NULL, 'ALL', 'ALL', 0, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"email","extAttrName":"EMAIL","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"fullname","extAttrName":"SURNAME","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"PULL","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"firstname","extAttrName":"ID","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"surname","extAttrName":"SURNAME","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"username","extAttrName":"USERNAME","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"userId","extAttrName":"EMAIL","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"PULL","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"mustChangePassword","extAttrName":"MUSTCHANGEPASSWORD","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"PULL","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"firstname","extAttrName":"ID","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, 'be24b061-019d-4e3e-baf0-0a6d0a45cb9c', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('resource-db-scripted', NULL, 'ALL', 'ALL', 0, NULL, NULL, NULL, 'ALL', '[{"anyType":"PRINTER","objectClass":"__PRINTER__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"key","extAttrName":"ID","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"name","extAttrName":"PRINTERNAME","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"location","extAttrName":"LOCATION","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"key","extAttrName":"ID","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, 'a6d017fd-a705-4507-bb7c-6ab6a6745997', NULL, NULL, '89d322db-9878-420c-b49c-67be13df9a12', NULL, NULL);
INSERT INTO public.externalresource VALUES ('rest-target-resource', NULL, 'ALL', 'ALL', 1, NULL, NULL, 0, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"connObjectLink":null,"items":[{"intAttrName":"firstname","extAttrName":"firstName","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"key","extAttrName":"key","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"password","extAttrName":"__PASSWORD__","connObjectKey":false,"password":true,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"username","extAttrName":"username","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"email","extAttrName":"email","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"surname","extAttrName":"surname","connObjectKey":false,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectKeyItem":{"intAttrName":"key","extAttrName":"key","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}}}]', 'ALL', NULL, '44c02549-19c3-483c-8025-4919c3283c37', NULL, NULL, NULL, NULL, NULL);
INSERT INTO public.externalresource VALUES ('resource-kafka', NULL, 'ALL', 'ALL', 0, NULL, NULL, NULL, 'ALL', '[{"anyType":"USER","objectClass":"__ACCOUNT__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"items":[{"intAttrName":"username","extAttrName":"__NAME__","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"password","extAttrName":"__PASSWORD__","connObjectKey":false,"password":true,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"email","extAttrName":"email","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"firstname","extAttrName":"givenName","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"surname","extAttrName":"lastName","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"userId","extAttrName":"email","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"PULL","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]},{"intAttrName":"fullname","extAttrName":"fullname","connObjectKey":false,"password":false,"mandatoryCondition":"false","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectLink":null}},{"anyType":"GROUP","objectClass":"__GROUP__","auxClasses":[],"syncToken":null,"ignoreCaseMatch":false,"uidOnCreate":null,"mapping":{"items":[{"intAttrName":"name","extAttrName":"__NAME__","connObjectKey":true,"password":false,"mandatoryCondition":"true","purpose":"BOTH","propagationJEXLTransformer":null,"pullJEXLTransformer":null,"transformers":[]}],"connObjectLink":null}}]', 'ALL', NULL, '01938bdf-7ac6-7149-a103-3ec9e74cc824', NULL, NULL, '01938c04-65a1-7944-884d-8a26b76bc01e', NULL, NULL);


--
-- Data for Name: externalresourcepropaction; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.externalresourcepropaction VALUES ('resource-testdb2', 'GenerateRandomPasswordPropagationActions');
INSERT INTO public.externalresourcepropaction VALUES ('resource-ldap', 'GenerateRandomPasswordPropagationActions');
INSERT INTO public.externalresourcepropaction VALUES ('resource-ldap', 'LDAPMembershipPropagationActions');


--
-- Data for Name: fiqlquery; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: formpropertydef; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: grelationship; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: grouptypeextension; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.grouptypeextension VALUES ('88a71478-30aa-4ee0-8b2b-6cb32e7ba264', 'f779c0d4-633b-4be5-8f57-32eb478a3ca5', 'PRINTER');
INSERT INTO public.grouptypeextension VALUES ('84c1490c-a1d9-4b91-859c-fafbb0113a85', '034740a9-fa10-453b-af37-dc7897e98fb1', 'USER');


--
-- Data for Name: grouptypeextension_class; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.grouptypeextension_class VALUES ('88a71478-30aa-4ee0-8b2b-6cb32e7ba264', 'other');
INSERT INTO public.grouptypeextension_class VALUES ('84c1490c-a1d9-4b91-859c-fafbb0113a85', 'csv');
INSERT INTO public.grouptypeextension_class VALUES ('84c1490c-a1d9-4b91-859c-fafbb0113a85', 'other');


--
-- Data for Name: implementation; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.implementation VALUES ('DefaultPasswordRuleConf1', '{"_class":"org.apache.syncope.common.lib.policy.DefaultPasswordRuleConf","maxLength":0,"minLength":8,"wordsNotPermitted":["notpermitted1","notpermitted2"]}', 'JAVA', 'PASSWORD_RULE');
INSERT INTO public.implementation VALUES ('DefaultPasswordRuleConf2', '{"_class":"org.apache.syncope.common.lib.policy.DefaultPasswordRuleConf","maxLength":0,"minLength":10,"digit":1,"wordsNotPermitted":["notpermitted1","notpermitted2"]}', 'JAVA', 'PASSWORD_RULE');
INSERT INTO public.implementation VALUES ('DefaultAccountRuleConf1', '{"_class":"org.apache.syncope.common.lib.policy.DefaultAccountRuleConf","maxLength":0,"minLength":0,"pattern":null,"allUpperCase":false,"allLowerCase":false,"wordsNotPermitted":[],"schemasNotPermitted":[],"prefixesNotPermitted":[],"suffixesNotPermitted":[]}', 'JAVA', 'ACCOUNT_RULE');
INSERT INTO public.implementation VALUES ('DefaultAccountRuleConf2', '{"_class":"org.apache.syncope.common.lib.policy.DefaultAccountRuleConf","maxLength":0,"minLength":4,"pattern":null,"allUpperCase":false,"allLowerCase":false,"wordsNotPermitted":[],"schemasNotPermitted":[],"prefixesNotPermitted":["notpermitted1","notpermitted2"],"suffixesNotPermitted":[]}', 'JAVA', 'ACCOUNT_RULE');
INSERT INTO public.implementation VALUES ('DefaultPasswordRuleConf3', '{"_class":"org.apache.syncope.common.lib.policy.DefaultPasswordRuleConf","maxLength":0,"minLength":10,"special":1,"specialChars":["@","!"],"digit":1,"lowercase":1,"uppercase":1,"wordsNotPermitted":["notpermitted1","notpermitted2"]}', 'JAVA', 'PASSWORD_RULE');
INSERT INTO public.implementation VALUES ('EmailAddressValidator', 'org.apache.syncope.core.persistence.common.attrvalue.EmailAddressValidator', 'JAVA', 'ATTR_VALUE_VALIDATOR');
INSERT INTO public.implementation VALUES ('TestDropdownValueProvider', 'import java.util.List
import org.apache.syncope.common.lib.to.AttributableTO
import org.apache.syncope.core.persistence.api.attrvalue.DropdownValueProvider

class TestDropdownValueProvider implements DropdownValueProvider {
List<String> getChoices(AttributableTO attributableTO) {
return ["A", "B"]
}
}', 'GROOVY', 'DROPDOWN_VALUE_PROVIDER');
INSERT INTO public.implementation VALUES ('BinaryValidator', 'org.apache.syncope.core.persistence.common.attrvalue.BinaryValidator', 'JAVA', 'ATTR_VALUE_VALIDATOR');
INSERT INTO public.implementation VALUES ('TestInboundCorrelationRule', '{"_class":"org.apache.syncope.common.lib.policy.DefaultInboundCorrelationRuleConf","name":"org.apache.syncope.common.lib.policy.DefaultInboundCorrelationRuleConf","schemas":["username","firstname"]}', 'JAVA', 'INBOUND_CORRELATION_RULE');
INSERT INTO public.implementation VALUES ('TestPushCorrelationRule', '{"_class":"org.apache.syncope.common.lib.policy.DefaultPushCorrelationRuleConf","name":"org.apache.syncope.common.lib.policy.DefaultPushCorrelationRuleConf","schemas":["surname"]}', 'JAVA', 'PUSH_CORRELATION_RULE');
INSERT INTO public.implementation VALUES ('GenerateRandomPasswordPropagationActions', 'org.apache.syncope.core.provisioning.java.propagation.GenerateRandomPasswordPropagationActions', 'JAVA', 'PROPAGATION_ACTIONS');
INSERT INTO public.implementation VALUES ('LDAPMembershipPropagationActions', 'org.apache.syncope.core.provisioning.java.propagation.LDAPMembershipPropagationActions', 'JAVA', 'PROPAGATION_ACTIONS');
INSERT INTO public.implementation VALUES ('MacroJobDelegate', 'org.apache.syncope.core.provisioning.java.job.MacroJobDelegate', 'JAVA', 'TASKJOB_DELEGATE');
INSERT INTO public.implementation VALUES ('LiveSyncJobDelegate', 'org.apache.syncope.core.provisioning.java.pushpull.LiveSyncJobDelegate', 'JAVA', 'TASKJOB_DELEGATE');
INSERT INTO public.implementation VALUES ('PullJobDelegate', 'org.apache.syncope.core.provisioning.java.pushpull.PullJobDelegate', 'JAVA', 'TASKJOB_DELEGATE');
INSERT INTO public.implementation VALUES ('PushJobDelegate', 'org.apache.syncope.core.provisioning.java.pushpull.PushJobDelegate', 'JAVA', 'TASKJOB_DELEGATE');
INSERT INTO public.implementation VALUES ('GroupMemberProvisionTaskJobDelegate', 'org.apache.syncope.core.provisioning.java.job.GroupMemberProvisionTaskJobDelegate', 'JAVA', 'TASKJOB_DELEGATE');
INSERT INTO public.implementation VALUES ('TestSampleJobDelegate', 'org.apache.syncope.fit.core.reference.TestSampleJobDelegate', 'JAVA', 'TASKJOB_DELEGATE');
INSERT INTO public.implementation VALUES ('ExpiredAccessTokenCleanup', 'org.apache.syncope.core.provisioning.java.job.ExpiredAccessTokenCleanup', 'JAVA', 'TASKJOB_DELEGATE');
INSERT INTO public.implementation VALUES ('LDAPMembershipPullActions', 'org.apache.syncope.core.provisioning.java.pushpull.LDAPMembershipPullActions', 'JAVA', 'INBOUND_ACTIONS');
INSERT INTO public.implementation VALUES ('ExpiredBatchCleanup', 'org.apache.syncope.core.provisioning.java.job.ExpiredBatchCleanup', 'JAVA', 'TASKJOB_DELEGATE');
INSERT INTO public.implementation VALUES ('SampleReportJobDelegate', '{"_class":"org.apache.syncope.fit.core.reference.SampleReportConf","stringValue":"a string","intValue":1,"longValue":45,"floatValue":1.2,"doubleValue":2.1}', 'JAVA', 'REPORT_DELEGATE');


--
-- Data for Name: inboundcorrelationruleentity; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.inboundcorrelationruleentity VALUES ('10e3d196-7486-4c88-aefd-59e40d93a0c1', '880f8553-069b-4aed-9930-2cd53873f544', 'USER', 'TestInboundCorrelationRule');


--
-- Data for Name: inboundpolicy; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.inboundpolicy VALUES ('66691e96-285f-4464-bc19-e68384ea4c85', 'a pull policy', 'IGNORE');
INSERT INTO public.inboundpolicy VALUES ('880f8553-069b-4aed-9930-2cd53873f544', 'another pull policy', 'ALL');
INSERT INTO public.inboundpolicy VALUES ('4ad10d94-e002-4b3f-b771-16089cc71da9', 'pull policy 1', 'IGNORE');
INSERT INTO public.inboundpolicy VALUES ('9454b0d7-2610-400a-be82-fc23cf553dd6', 'pull policy for java rule', 'IGNORE');


--
-- Data for Name: jobstatus; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: linkedaccount; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: livesynctask; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: livesynctaskaction; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: livesynctaskexec; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: macrotask; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: macrotaskcommand; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: macrotaskexec; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: mailtemplate; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.mailtemplate VALUES ('requestPasswordReset', '<html> <body> <p>Hi, a password reset was requested for ${user.getUsername()}.</p>  <p>In order to complete this request, you need to visit this <a href="http://localhost:9080/syncope-enduser/confirmpasswordreset?token=${input[0].replaceAll('' '', ''%20'')}">link</a></p>.  <p>If you did not request this reset, just ignore the present e-mail.</p>  <p>Best regards.</p> </body> </html>', 'Hi, a password reset was requested for ${user.getUsername()}.  In order to complete this request, you need to visit this link:  http://localhost:9080/syncope-enduser/confirmpasswordreset?token=${input[0].replaceAll('' '', ''%20'')}  If you did not request this reset, just ignore the present e-mail.  Best regards.');
INSERT INTO public.mailtemplate VALUES ('confirmPasswordReset', '<html> <body> <p>Hi,<br/> we are happy to inform you that the password request was successfully executed for your account.</p>  <p>Best regards.</p> </body> </html>', 'Hi, we are happy to inform you that the password request was successfully executed for your account.  Best regards.');
INSERT INTO public.mailtemplate VALUES ('test', NULL, NULL);
INSERT INTO public.mailtemplate VALUES ('optin', '<html> <body> <h3>Hi ${user.getPlainAttr("firstname").get().values[0]} ${user.getPlainAttr("surname").get().values[0]}, welcome to Syncope!</h3>  <p>    Your username is ${user.username}.<br/>    Your email address is ${user.getPlainAttr("email").get().values[0]}.    Your email address inside a <a href="http://localhost/?email=${user.getPlainAttr("email").get().values[0].replace(''@'', ''%40'')}">link</a>. </p>  <p>     This message was sent to the following recipients: <ul>
 $$ for (recipient: recipients) {
Na   <li>${recipient.getPlainAttr("email").get().values[0]}</li>
 $$ }
 </ul>
  because one of the following events occurred: <ul>
 $$ for (event: events) {
   <li>${event}</li>
 $$ }
 </ul>
 </p> 
 $$ if (!empty(user.memberships)) {
 You have been provided with the following groups:
 <ul>
 $$ for(membership : user.memberships) {
   <li>${membership.groupName}</li>
 $$ }
 </ul>
 $$ }
 </body> </html>', 'Hi ${user.getPlainAttr("firstname").get().values[0]} ${user.getPlainAttr("surname").get().values[0]}, welcome to Syncope!  Your username is ${user.username}. Your email address is ${user.getPlainAttr("email").get().values[0]}. Your email address inside a link: http://localhost/?email=${user.getPlainAttr("email").get().values[0].replace(''@'', ''%40'')}  This message was sent to the following recipients:
 $$ for (recipient: recipients) {
   * ${recipient.getPlainAttr("email").get().values[0]}
 $$ }
 
 because one of the following events occurred:
 $$ for (event: events) {
   * ${event}
 $$ }
 
 $$ if (!empty(user.memberships)) {
 You have been provided with the following groups:
 $$ for(membership : user.memberships) {
   * ${membership.groupName}
 $$ }
 $$ }
');


--
-- Data for Name: networkservice; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.networkservice VALUES ('01a25b45-0719-7337-816e-11ab61f45503', 'http://localhost:9080/syncope/rest/', 'CORE');


--
-- Data for Name: notification; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.notification VALUES ('e00945b5-1184-4d43-8e45-4318a8dcdfd4', 1, '["[CUSTOM]:[]:[]:[requestPasswordReset]:[SUCCESS]"]', 'email', NULL, 1, 'admin@syncope.apache.org', NULL, 'Password Reset request', 'FAILURES', NULL, 'requestPasswordReset');
INSERT INTO public.notification VALUES ('bef0c250-e8a7-4848-bb63-2564fc409ce2', 1, '["[CUSTOM]:[]:[]:[confirmPasswordReset]:[SUCCESS]"]', 'email', NULL, 1, 'admin@syncope.apache.org', NULL, 'Password Reset successful', 'FAILURES', NULL, 'confirmPasswordReset');
INSERT INTO public.notification VALUES ('9e2b911c-25de-4c77-bcea-b86ed9451050', 1, '["[CUSTOM]:[]:[]:[unexisting1]:[FAILURE]", "[CUSTOM]:[]:[]:[unexisting2]:[SUCCESS]"]', 'email', '$groups==7', 0, 'test@syncope.apache.org', NULL, 'Test subject', 'FAILURES', NULL, 'test');


--
-- Data for Name: notificationtask; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.notificationtask VALUES ('e1e520f0-2cbd-4e11-9a89-ea58a0f957e7', NULL, NULL, 1, 'NOTIFICATION-81', '["recipient@prova.org"]', 'admin@prova.org', 'Notification for SYNCOPE-81', 'NOTIFICATION-81', 'ALL', 'e00945b5-1184-4d43-8e45-4318a8dcdfd4');


--
-- Data for Name: notificationtaskexec; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.notificationtaskexec VALUES ('01a25b45-54a6-7644-b227-eb6299de9ea0', '2026-12-09 14:46:40.179373+00', 'admin', 'FROM: admin@prova.org
TO: recipient@prova.org
SUBJECT: Notification for SYNCOPE-81

NOTIFICATION-81

NOTIFICATION-81
', '2026-12-09 14:46:40.03895+00', 'SENT', 'e1e520f0-2cbd-4e11-9a89-ea58a0f957e7');


--
-- Data for Name: oidcopentity; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: oidcrpclientapp; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: passwordmanagement; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.passwordmanagement VALUES ('DefaultSyncopePasswordManagement', 'Syncope password management module', true, '{"_class":"org.apache.syncope.common.lib.password.SyncopePasswordManagementConf","domain":"Master","searchFilter":"username=={user}","basicAuthUsername":"admin","basicAuthPassword":"password", "headers":{}}');
INSERT INTO public.passwordmanagement VALUES ('DefaultLDAPPasswordManagement', 'LDAP password module', false, '{ "_class": "org.apache.syncope.common.lib.password.LDAPPasswordManagementConf","usernameAttribute":"uid","bindDn": "uid=admin,ou=system","bindCredential":"secret","ldapUrl":"ldap://localhost:1389","searchFilter":"cn={user}","baseDn":"ou=People,o=isp","subtreeSearch":true}');
INSERT INTO public.passwordmanagement VALUES ('DefaultJDBCPasswordManagement', 'JDBC Password Module', false, '{"_class":"org.apache.syncope.common.lib.password.JDBCPasswordManagementConf","sql":"SELECT * FROM users_table WHERE name=?","dialect":"org.hibernate.dialect.H2Dialect","driverClass":"org.h2.Driver","url":"jdbc:h2:tcp://localhost:9092/mem:authdb;DB_CLOSE_DELAY=-1","user":"sa","password":"sa","defaultCatalog":null,"defaultSchema":null,"healthQuery":null,"idleTimeout":600.000000000,"dataSourceName":null,"minPoolSize":6,"maxPoolSize":18,"maxPoolWait":2.000000000,"poolSuspension":false,"poolTimeoutMillis":1000,"poolLeakThreshold":6.000000000,"sqlChangePassword":"UPDATE users_table SET password=? WHERE name=?","sqlFindEmail":"SELECT email FROM users_table WHERE name=?","sqlFindPhone":"SELECT phoneNumber FROM users_table WHERE name=?","sqlFindUser":"SELECT * FROM users_table WHERE name=?","sqlGetSecurityQuestions":null,"sqlUpdateSecurityQuestions":null,"sqlUnlockAccount":null,"sqlDeleteSecurityQuestions":null}');
INSERT INTO public.passwordmanagement VALUES ('DefaultRESTPasswordManagement', 'REST Password Module', false, '{"_class":"org.apache.syncope.common.lib.password.RESTPasswordManagementConf","endpointUsername":"admin","endpointPassword":"password","endpointUrlChange":"http://localhost:9080/syncope-fit-build-tools/cxf/rest/changePassword","endpointUrlAccountUnlock":"http://localhost:9080/syncope-fit-build-tools/cxf/rest/unlockAccount","endpointUrlEmail":"http://localhost:9080/syncope-fit-build-tools/cxf/rest/findEmail","endpointUrlPhone":"http://localhost:9080/syncope-fit-build-tools/cxf/rest/findPhone","endpointUrlSecurityQuestions":"http://localhost:9080/syncope-fit-build-tools/cxf/rest/securityQuestions","endpointUrlUser":"http://localhost:9080/syncope-fit-build-tools/cxf/rest/findUser"}');


--
-- Data for Name: passwordpolicy; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.passwordpolicy VALUES ('ce93fcda-dc3a-4369-a7b0-a6108c261c85', 'a password policy', 1, 1);
INSERT INTO public.passwordpolicy VALUES ('986d1236-3ac5-4a19-810c-5ab21d79cba1', 'sample password policy', 1, 0);
INSERT INTO public.passwordpolicy VALUES ('55e5de0b-c79c-4e66-adda-251b6fb8579a', 'sample password policy', 0, 0);


--
-- Data for Name: passwordpolicyrule; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.passwordpolicyrule VALUES ('ce93fcda-dc3a-4369-a7b0-a6108c261c85', 'DefaultPasswordRuleConf1');
INSERT INTO public.passwordpolicyrule VALUES ('986d1236-3ac5-4a19-810c-5ab21d79cba1', 'DefaultPasswordRuleConf2');
INSERT INTO public.passwordpolicyrule VALUES ('55e5de0b-c79c-4e66-adda-251b6fb8579a', 'DefaultPasswordRuleConf3');


--
-- Data for Name: plainschema; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.plainschema VALUES ('fullname', NULL, NULL, NULL, 'true', NULL, 0, 0, NULL, 'String', 1, 'minimal user', NULL, NULL);
INSERT INTO public.plainschema VALUES ('userId', NULL, NULL, NULL, 'true', NULL, 0, 0, NULL, 'String', 1, 'minimal user', NULL, 'EmailAddressValidator');
INSERT INTO public.plainschema VALUES ('loginDate', NULL, 'yyyy-MM-dd', NULL, 'false', NULL, 1, 0, NULL, 'Date', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('firstname', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'minimal user', NULL, NULL);
INSERT INTO public.plainschema VALUES ('surname', NULL, NULL, NULL, 'true', NULL, 0, 0, NULL, 'String', 0, 'minimal user', NULL, NULL);
INSERT INTO public.plainschema VALUES ('ctype', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('email', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'minimal user', NULL, 'EmailAddressValidator');
INSERT INTO public.plainschema VALUES ('activationDate', NULL, 'yyyy-MM-dd''T''HH:mm:ss.SSSZ', NULL, 'false', NULL, 0, 0, NULL, 'Date', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('uselessReadonly', NULL, NULL, NULL, 'false', NULL, 0, 1, NULL, 'String', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('cool', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'Boolean', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('gender', NULL, NULL, '{"M":"Male","F":"Female"}', 'false', NULL, 0, 0, NULL, 'Enum', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('dd', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'Dropdown', 0, 'other', 'TestDropdownValueProvider', NULL);
INSERT INTO public.plainschema VALUES ('aLong', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'Long', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('makeItDouble', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'Long', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('obscure', 'SHA', NULL, NULL, 'false', NULL, 0, 0, '7abcdefghilmnopqrstuvz9#', 'Encrypted', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('photo', NULL, NULL, NULL, 'false', 'image/jpeg', 0, 0, NULL, 'Binary', 0, 'other', NULL, NULL);
INSERT INTO public.plainschema VALUES ('icon', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'minimal group', NULL, NULL);
INSERT INTO public.plainschema VALUES ('show', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'Boolean', 0, 'minimal group', NULL, NULL);
INSERT INTO public.plainschema VALUES ('rderived_sx', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'minimal group', NULL, NULL);
INSERT INTO public.plainschema VALUES ('rderived_dx', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'minimal group', NULL, NULL);
INSERT INTO public.plainschema VALUES ('title', NULL, NULL, NULL, 'false', NULL, 1, 0, NULL, 'String', 0, 'minimal group', NULL, NULL);
INSERT INTO public.plainschema VALUES ('originalName', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 1, 'minimal group', NULL, NULL);
INSERT INTO public.plainschema VALUES ('subscriptionDate', NULL, 'yyyy-MM-dd''T''HH:mm:ss.SSSZ', NULL, 'false', NULL, 0, 0, NULL, 'Date', 0, 'generic membership', NULL, NULL);
INSERT INTO public.plainschema VALUES ('mderived_sx', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'generic membership', NULL, NULL);
INSERT INTO public.plainschema VALUES ('mderived_dx', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'generic membership', NULL, NULL);
INSERT INTO public.plainschema VALUES ('postalAddress', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'generic membership', NULL, NULL);
INSERT INTO public.plainschema VALUES ('model', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'minimal printer', NULL, NULL);
INSERT INTO public.plainschema VALUES ('location', NULL, NULL, NULL, 'false', NULL, 0, 0, NULL, 'String', 0, 'minimal printer', NULL, NULL);


--
-- Data for Name: propagationpolicy; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.propagationpolicy VALUES ('89d322db-9878-420c-b49c-67be13df9a12', 'sample propagation policy', '10000', 'FIXED', 1, 5, 0);
INSERT INTO public.propagationpolicy VALUES ('01938c04-65a1-7944-884d-8a26b76bc01e', 'queue propagation policy', '1000', 'FIXED', 0, 3, 0);


--
-- Data for Name: propagationtask; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.propagationtask VALUES ('1e697572-b896-484c-ae7f-0c8f63fcbc6c', NULL, 'USER', NULL, '1417acbe-cbf6-4277-9372-e75e04f97000', '__ACCOUNT__', NULL, 'UPDATE', '{"attributes":[{"name":"__PASSWORD__","value":[{"readOnly":false,"disposed":false,"encryptedBytes":"m9nh2US0Sa6m+cXccCq0Xw==","base64SHA1Hash":"GFJ69qfjxEOdrmt+9q+0Cw2uz60="}]},{"name":"__NAME__","value":["userId"],"nameValue":"userId"},{"name":"fullname","value":["fullname"]},{"name":"type","value":["type"]}]}', 'ws-target-resource-2');
INSERT INTO public.propagationtask VALUES ('b8870cfb-3c1e-4fc4-abcb-2559826232e6', NULL, 'USER', NULL, '1417acbe-cbf6-4277-9372-e75e04f97000', '__ACCOUNT__', NULL, 'CREATE', '{"attributes":[{"name":"__PASSWORD__","value":[{"readOnly":false,"disposed":false,"encryptedBytes":"m9nh2US0Sa6m+cXccCq0Xw==","base64SHA1Hash":"GFJ69qfjxEOdrmt+9q+0Cw2uz60="}]},{"name":"__NAME__","value":["userId"],"nameValue":"userId"},{"name":"fullname","value":["fullname"]},{"name":"type","value":["type"]}]}', 'ws-target-resource-2');
INSERT INTO public.propagationtask VALUES ('316285cc-ae52-4ea2-a33b-7355e189ac3f', NULL, 'USER', NULL, '1417acbe-cbf6-4277-9372-e75e04f97000', '__ACCOUNT__', NULL, 'DELETE', '{"attributes":[{"name":"__PASSWORD__","value":[{"readOnly":false,"disposed":false,"encryptedBytes":"m9nh2US0Sa6m+cXccCq0Xw==","base64SHA1Hash":"GFJ69qfjxEOdrmt+9q+0Cw2uz60="}]},{"name":"__NAME__","value":["userId"],"nameValue":"userId"},{"name":"type","value":["type"]}]}', 'ws-target-resource-2');
INSERT INTO public.propagationtask VALUES ('025c956d-ea88-4bd7-9e44-2f35e0aa7055', NULL, 'USER', NULL, '1417acbe-cbf6-4277-9372-e75e04f97000', '__ACCOUNT__', NULL, 'UPDATE', '{"attributes":[{"name":"__PASSWORD__","value":[{"readOnly":false,"disposed":false,"encryptedBytes":"m9nh2US0Sa6m+cXccCq0Xw==","base64SHA1Hash":"GFJ69qfjxEOdrmt+9q+0Cw2uz60="}]},{"name":"__NAME__","value":["userId"],"nameValue":"userId"},{"name":"fullname","value":["fullname"]},{"name":"type","value":["type"]}]}', 'ws-target-resource-1');
INSERT INTO public.propagationtask VALUES ('d6c2d6d3-6329-44c1-9187-f1469ead1cfa', NULL, 'USER', NULL, '1417acbe-cbf6-4277-9372-e75e04f97000', '__ACCOUNT__', NULL, 'UPDATE', '{"attributes":[{"name":"__PASSWORD__","value":[{"readOnly":false,"disposed":false,"encryptedBytes":"m9nh2US0Sa6m+cXccCq0Xw==","base64SHA1Hash":"GFJ69qfjxEOdrmt+9q+0Cw2uz60="}]},{"name":"__NAME__","value":["userId"],"nameValue":"userId"},{"name":"fullname","value":["fullname"]},{"name":"type","value":["type"]}]}', 'ws-target-resource-nopropagation');
INSERT INTO public.propagationtask VALUES ('0f618183-17ce-48bc-80bc-cc535f38983a', NULL, 'USER', NULL, '1417acbe-cbf6-4277-9372-e75e04f97000', '__ACCOUNT__', NULL, 'CREATE', '{"attributes":[{"name":"__PASSWORD__","value":[{"readOnly":false,"disposed":false,"encryptedBytes":"m9nh2US0Sa6m+cXccCq0Xw==","base64SHA1Hash":"GFJ69qfjxEOdrmt+9q+0Cw2uz60="}]},{"name":"__NAME__","value":["userId"],"nameValue":"userId"},{"name":"fullname","value":["fullname"]},{"name":"type","value":["type"]}]}', 'resource-testdb');


--
-- Data for Name: propagationtaskexec; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.propagationtaskexec VALUES ('e58ca1c7-178a-4012-8a71-8aa14eaf0655', '2015-12-17 08:42:00+00', NULL, NULL, '2015-12-17 08:40:00+00', 'SUCCESS', '1e697572-b896-484c-ae7f-0c8f63fcbc6c');
INSERT INTO public.propagationtaskexec VALUES ('c3290f8b-caf9-4a85-84fb-fb619b65cd49', '2015-12-17 08:42:00+00', NULL, NULL, '2015-12-17 08:40:00+00', 'SUCCESS', '025c956d-ea88-4bd7-9e44-2f35e0aa7055');
INSERT INTO public.propagationtaskexec VALUES ('d789462f-e395-424f-bd8e-0db44a93222f', '2015-12-17 08:42:00+00', NULL, NULL, '2015-12-17 08:40:00+00', 'SUCCESS', 'd6c2d6d3-6329-44c1-9187-f1469ead1cfa');


--
-- Data for Name: pulltask; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.pulltask VALUES ('c41b9b71-9bfa-4f90-89f2-84787def4c5c', 1, NULL, NULL, 'CSV (update matching; assign unmatching)', NULL, 'UPDATE', 1, 1, 1, 1, 'ASSIGN', 0, 'INCREMENTAL', 'PullJobDelegate', 'resource-csv', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.pulltask VALUES ('83f7e85d-9774-43fe-adba-ccd856312994', 1, NULL, NULL, 'TestDB Task', NULL, 'UPDATE', 1, 0, 1, 1, 'PROVISION', 0, 'FULL_RECONCILIATION', 'PullJobDelegate', 'resource-testdb', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.pulltask VALUES ('81d88f73-d474-4450-9031-605daa4e313f', 1, NULL, NULL, 'TestDB2 Task', NULL, 'UPDATE', 1, 0, 1, 1, 'PROVISION', 0, 'FULL_RECONCILIATION', 'PullJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.pulltask VALUES ('7c2242f4-14af-4ab5-af31-cdae23783655', 1, NULL, NULL, 'TestDB Pull Task', NULL, 'UPDATE', 1, 1, 1, 1, 'PROVISION', 0, 'FULL_RECONCILIATION', 'PullJobDelegate', 'resource-db-pull', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.pulltask VALUES ('1e419ca4-ea81-4493-a14f-28b90113686d', 1, NULL, NULL, 'LDAP Pull Task', NULL, 'UPDATE', 1, 1, 1, 0, 'PROVISION', 0, 'FULL_RECONCILIATION', 'PullJobDelegate', 'resource-ldap', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.pulltask VALUES ('986867e2-993b-430e-8feb-aa9abb4c1dcd', 1, NULL, NULL, 'CSV Task (update matching; provision unmatching)', NULL, 'UPDATE', 1, 1, 1, 1, 'PROVISION', 0, 'INCREMENTAL', 'PullJobDelegate', 'resource-csv', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.pulltask VALUES ('feae4e57-15ca-40d9-b973-8b9015efca49', 1, NULL, NULL, 'CSV (unlink matching; ignore unmatching)', NULL, 'UNLINK', 1, 1, 1, 1, 'IGNORE', 0, 'FULL_RECONCILIATION', 'PullJobDelegate', 'resource-csv', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.pulltask VALUES ('55d5e74b-497e-4bc0-9156-73abef4b9adc', 1, NULL, NULL, 'CSV (ignore matching; assign unmatching)', NULL, 'IGNORE', 1, 1, 1, 1, 'ASSIGN', 0, 'FULL_RECONCILIATION', 'PullJobDelegate', 'resource-csv', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.pulltask VALUES ('30cfd653-257b-495f-8665-281281dbcb3d', 1, NULL, NULL, 'Scripted SQL', NULL, 'UPDATE', 1, 0, 1, 0, 'PROVISION', 0, 'INCREMENTAL', 'PullJobDelegate', 'resource-db-scripted', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);


--
-- Data for Name: pulltaskaction; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.pulltaskaction VALUES ('1e419ca4-ea81-4493-a14f-28b90113686d', 'LDAPMembershipPullActions');


--
-- Data for Name: pulltaskexec; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: pushcorrelationruleentity; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.pushcorrelationruleentity VALUES ('24463935-32a0-4272-bc78-04d6d0adc69e', 'fb6530e5-892d-4f47-a46b-180c5b6c5c83', 'USER', 'TestPushCorrelationRule');


--
-- Data for Name: pushpolicy; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.pushpolicy VALUES ('fb6530e5-892d-4f47-a46b-180c5b6c5c83', 'a push policy', 'IGNORE');


--
-- Data for Name: pushtask; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.pushtask VALUES ('af558be4-9d2f-4359-bf85-a554e6e90be1', 1, NULL, NULL, 'Export on resource-testdb2.1', NULL, 'IGNORE', 1, 1, 1, 1, 'ASSIGN', '{"USER":"surname==Vivaldi","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('97f327b6-2eff-4d35-85e8-d581baaab855', 1, NULL, NULL, 'Export on resource-testdb2.2', NULL, 'IGNORE', 1, 1, 1, 1, 'PROVISION', '{"USER":"surname==Bellini","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('03aa2a04-4881-4573-9117-753f81b04865', 1, NULL, NULL, 'Export on resource-testdb2.3', NULL, 'IGNORE', 1, 1, 1, 1, 'UNLINK', '{"USER":"surname==Puccini","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('5e5f7c7e-9de7-4c6a-99f1-4df1af959807', 1, NULL, NULL, 'Export on resource-testdb2.4', NULL, 'IGNORE', 1, 1, 1, 1, 'IGNORE', '{"USER":"surname==Verdi","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('0bc11a19-6454-45c2-a4e3-ceef84e5d79b', 1, NULL, NULL, 'Export on resource-testdb2.5', NULL, 'UPDATE', 1, 1, 1, 1, 'ASSIGN', '{"USER":"username==_NO_ONE_","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('ec674143-480a-4816-98ad-b61fa090821e', 1, NULL, NULL, 'Export on resource-testdb2.6', NULL, 'DEPROVISION', 1, 1, 1, 1, 'IGNORE', '{"USER":"surname==Verdi","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('c46edc3a-a18b-4af2-b707-f4a415507496', 1, NULL, NULL, 'Export on resource-testdb2.7', NULL, 'UNASSIGN', 1, 1, 1, 1, 'IGNORE', '{"USER":"surname==Rossini","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('51318433-cce4-4f71-8f45-9534b6c9c819', 1, NULL, NULL, 'Export on resource-testdb2.8', NULL, 'LINK', 1, 1, 1, 1, 'IGNORE', '{"USER":"surname==Verdi","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('24b1be9c-7e3b-443a-86c9-798ebce5eaf2', 1, NULL, NULL, 'Export on resource-testdb2.9', NULL, 'UNLINK', 1, 1, 1, 1, 'IGNORE', '{"USER":"surname==Verdi","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('375c7b7f-9e3a-4833-88c9-b7787b0a69f2', 1, NULL, NULL, 'Export on resource-testdb2.10', NULL, 'UPDATE', 1, 1, 1, 1, 'IGNORE', '{"USER":"surname==Verdi","GROUP":"name==_NO_ONE_"}', 'PushJobDelegate', 'resource-testdb2', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.pushtask VALUES ('fd905ba5-9d56-4f51-83e2-859096a67b75', 1, NULL, NULL, 'Export on resource-ldap', NULL, 'UNLINK', 1, 1, 1, 1, 'ASSIGN', '{"USER":"username==_NO_ONE_","GROUP":"name==citizen"}', 'PushJobDelegate', 'resource-ldap', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');


--
-- Data for Name: pushtaskaction; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: pushtaskexec; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: realm; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.realm VALUES ('e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', '/', '/', NULL, NULL, NULL, NULL, NULL, NULL, '986d1236-3ac5-4a19-810c-5ab21d79cba1', NULL);
INSERT INTO public.realm VALUES ('722f3d84-9c2b-4525-8f6e-e4b82c55a36c', '/odd', 'odd', NULL, NULL, '06e2ed52-6966-44aa-a177-a0ca7434201f', NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL, NULL);
INSERT INTO public.realm VALUES ('c5b75db1-fce7-470f-b780-3b9934d82a9d', '/even', 'even', NULL, NULL, NULL, NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL, NULL);
INSERT INTO public.realm VALUES ('0679e069-7355-4b20-bd11-a5a0a5453c7c', '/even/two', 'two', NULL, NULL, '20ab5a8c-4b0c-432c-b957-f7fb9784d9f7', NULL, NULL, 'c5b75db1-fce7-470f-b780-3b9934d82a9d', 'ce93fcda-dc3a-4369-a7b0-a6108c261c85', NULL);


--
-- Data for Name: realm_anytypeclass; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: realm_externalresource; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: realmaction; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: relationshiptype; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.relationshiptype VALUES ('inclusion', 'Models the act that an object is included in another', 'PRINTER', 'PRINTER');
INSERT INTO public.relationshiptype VALUES ('neighborhood', 'Models the act that an object is near another', 'USER', 'PRINTER');


--
-- Data for Name: relationshiptypeextension; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: reltypeextension_class; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: remediation; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: report; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.report VALUES ('0062ea9c-924d-4ecf-9961-4492a8cc6d1b', 1, NULL, 'pdf', 'application/pdf', 'test', 'SampleReportJobDelegate');


--
-- Data for Name: reportexec; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.reportexec VALUES ('c13f39c5-0d35-4bff-ba79-3cd5de940369', '2012-02-26 14:41:04+00', NULL, NULL, '2012-02-26 14:40:04+00', 'SUCCESS', NULL, '0062ea9c-924d-4ecf-9961-4492a8cc6d1b');


--
-- Data for Name: saml2idpentity; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: saml2spclientapp; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: schedtask; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.schedtask VALUES ('e95555d2-1b09-42c8-b25b-f4c4ec597979', 1, '0 0 0 1 * ?', NULL, 'SampleJob Task', 'TestSampleJobDelegate');
INSERT INTO public.schedtask VALUES ('89de5014-e3f5-4462-84d8-d97575740baf', 1, '0 0/5 * * * ?', NULL, 'Access Token Cleanup Task', 'ExpiredAccessTokenCleanup');
INSERT INTO public.schedtask VALUES ('8ea0ea51-ce08-4fe3-a0c8-c281b31b5893', 1, '0 0/5 * * * ?', NULL, 'Expired Batch Operations Cleanup Task', 'ExpiredBatchCleanup');


--
-- Data for Name: schedtaskexec; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: securityquestion; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.securityquestion VALUES ('887028ea-66fc-41e7-b397-620d7ea6dfbb', 'What''s your mother''s maiden name?');


--
-- Data for Name: sraroute; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.sraroute VALUES ('ec7bada2-3dd6-460c-8441-65521d005ffa', 1, NULL, NULL, 0, 'basic1', NULL, '[{"cond":null,"factory":"METHOD","args":"GET"}]', NULL, 'PROTECTED', 'http://httpbin.org:80');


--
-- Data for Name: syncopebatch; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: syncopedomain; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncopedomain VALUES ('Two', '{"_class":"org.apache.syncope.common.keymaster.client.api.model.JPADomain","key":"Two","adminPassword":"2AA60A8FF7FCD473D321E0146AFD9E26DF395147","adminCipherAlgorithm":"SHA","adminMfaSecret":null,"content":"<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<!--\nLicensed to the Apache Software Foundation (ASF) under one\nor more contributor license agreements.  See the NOTICE file\ndistributed with this work for additional information\nregarding copyright ownership.  The ASF licenses this file\nto you under the Apache License, Version 2.0 (the\n\"License\"); you may not use this file except in compliance\nwith the License.  You may obtain a copy of the License at\n\n  http://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing,\nsoftware distributed under the License is distributed on an\n\"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY\nKIND, either express or implied.  See the License for the\nspecific language governing permissions and limitations\nunder the License.\n-->\n<dataset>\n  <Realm id=\"ea696a4f-e77a-4ef1-be67-8f8093bc8686\" name=\"/\" fullPath=\"/\"/>\n\n  <AnyType id=\"USER\" kind=\"USER\"/>\n  <AnyTypeClass id=\"BaseUser\"/>\n  <AnyType_AnyTypeClass anyType_id=\"USER\" anyTypeClass_id=\"BaseUser\"/>\n\n  <AnyType id=\"GROUP\" kind=\"GROUP\"/>\n        \n  <Implementation id=\"EmailAddressValidator\" type=\"ATTR_VALUE_VALIDATOR\" engine=\"JAVA\"\n                  body=\"org.apache.syncope.core.persistence.common.attrvalue.EmailAddressValidator\"/>\n  <SyncopeSchema id=\"email\"/>\n  <PlainSchema id=\"email\" type=\"String\" anyTypeClass_id=\"BaseUser\"\n               mandatoryCondition=\"false\" multivalue=\"0\" uniqueConstraint=\"0\" readonly=\"0\"\n               validator_id=\"EmailAddressValidator\"/>\n\n  <Implementation id=\"BinaryValidator\" type=\"ATTR_VALUE_VALIDATOR\" engine=\"JAVA\"\n                  body=\"org.apache.syncope.core.persistence.common.attrvalue.BinaryValidator\"/>\n\n  <Implementation id=\"MacroJobDelegate\" type=\"TASKJOB_DELEGATE\" engine=\"JAVA\"\n                  body=\"org.apache.syncope.core.provisioning.java.job.MacroJobDelegate\"/>\n\n  <Implementation id=\"PullJobDelegate\" type=\"TASKJOB_DELEGATE\" engine=\"JAVA\"\n                  body=\"org.apache.syncope.core.provisioning.java.pushpull.PullJobDelegate\"/>\n  <Implementation id=\"PushJobDelegate\" type=\"TASKJOB_DELEGATE\" engine=\"JAVA\"\n                  body=\"org.apache.syncope.core.provisioning.java.pushpull.PushJobDelegate\"/>\n  <Implementation id=\"GroupMemberProvisionTaskJobDelegate\" type=\"TASKJOB_DELEGATE\" engine=\"JAVA\"\n                  body=\"org.apache.syncope.core.provisioning.java.job.GroupMemberProvisionTaskJobDelegate\"/>\n\n  <Implementation id=\"ExpiredAccessTokenCleanup\" type=\"TASKJOB_DELEGATE\" engine=\"JAVA\"\n                  body=\"org.apache.syncope.core.provisioning.java.job.ExpiredAccessTokenCleanup\"/>\n  <SchedTask id=\"89de5014-e3f5-4462-84d8-d97575740baf\" name=\"Access Token Cleanup Task\"  active=\"1\"\n             jobDelegate_id=\"ExpiredAccessTokenCleanup\" cronExpression=\"0 0/5 * * * ?\"/>\n  <Implementation id=\"ExpiredBatchCleanup\" type=\"TASKJOB_DELEGATE\" engine=\"JAVA\"\n                  body=\"org.apache.syncope.core.provisioning.java.job.ExpiredBatchCleanup\"/>\n  <SchedTask id=\"8ea0ea51-ce08-4fe3-a0c8-c281b31b5893\" name=\"Expired Batch Operations Cleanup Task\"  active=\"1\"\n             jobDelegate_id=\"ExpiredBatchCleanup\" cronExpression=\"0 0/5 * * * ?\"/>\n\n  <!-- Password reset notifications -->\n  <MailTemplate id=\"requestPasswordReset\"\n                textTemplate=\"Hi,\na password reset was requested for ${user.getUsername()}.\n\nIn order to complete this request, you need to visit this link:\n\nhttp://localhost:9080/syncope-enduser/confirmpasswordreset?token=${input[0].replaceAll('' '', ''%20'')}\n\nIf you did not request this reset, just ignore the present e-mail.\n\nBest regards.\"\n                htmlTemplate=\"&lt;html&gt;\n&lt;body&gt;\n&lt;p&gt;Hi,\na password reset was requested for ${user.getUsername()}.&lt;/p&gt;\n\n&lt;p&gt;In order to complete this request, you need to visit this \n&lt;a href=&quot;http://localhost:9080/syncope-enduser/confirmpasswordreset?token=${input[0].replaceAll('' '', ''%20'')}&quot;&gt;link&lt;/a&gt;&lt;/p&gt;.\n\n&lt;p&gt;If you did not request this reset, just ignore the present e-mail.&lt;/p&gt;\n\n&lt;p&gt;Best regards.&lt;/p&gt;\n&lt;/body&gt;\n&lt;/html&gt;\"/>\n  <MailTemplate id=\"confirmPasswordReset\"\n                textTemplate=\"Hi,\nwe are happy to inform you that the password request was successfully executed for your account.\n\nBest regards.\"\n                htmlTemplate=\"&lt;html&gt;\n&lt;body&gt;\n&lt;p&gt;Hi,&lt;/br&gt;\nwe are happy to inform you that the password request was successfully executed for your account.&lt;/p&gt;\n\n&lt;p&gt;Best regards.&lt;/p&gt;\n&lt;/body&gt;\n&lt;/html&gt;\"/>\n\n  <Notification id=\"c74b4616-9c63-4350-b4bf-ae0077b1ae6a\" active=\"1\" recipientAttrName=\"email\" selfAsRecipient=\"1\" \n                sender=\"admin@syncope.apache.org\" subject=\"Password Reset request\" template_id=\"requestPasswordReset\" \n                traceLevel=\"FAILURES\" events=''[\"[CUSTOM]:[]:[]:[requestPasswordReset]:[SUCCESS]\"]''/> \n  <AnyAbout id=\"0d4e37a1-a4f4-4865-afcb-4be01da3da53\" anyType_id=\"USER\" notification_id=\"c74b4616-9c63-4350-b4bf-ae0077b1ae6a\" anyType_filter=\"token!=$null\"/>\n  \n  <Notification id=\"71769807-7f74-4dc3-ba61-e4a7a00eb8ad\" active=\"1\" recipientAttrName=\"email\" selfAsRecipient=\"1\" \n                sender=\"admin@syncope.apache.org\" subject=\"Password Reset successful\" template_id=\"confirmPasswordReset\" \n                traceLevel=\"FAILURES\" events=''[\"[CUSTOM]:[]:[]:[confirmPasswordReset]:[SUCCESS]\"]''/> \n\n  <ConnInstance id=\"b7ea96c3-c633-488b-98a0-b52ac35850f7\" bundleName=\"net.tirasa.connid.bundles.ldap\" displayName=\"LDAP\"\n                adminRealm_id=\"ea696a4f-e77a-4ef1-be67-8f8093bc8686\"\n                location=\"${syncope.connid.location}\"\n                connectorName=\"net.tirasa.connid.bundles.ldap.LdapConnector\"\n                version=\"1.5.11\" \n                jsonConf=''[{\"schema\":{\"name\":\"synchronizePasswords\",\"displayName\":\"Enable Password Synchronization\",\"helpMessage\":\"If true, the connector will synchronize passwords. The Password Capture Plugin needs to be installed for password synchronization to work.\",\"type\":\"boolean\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"false\"]},{\"schema\":{\"name\":\"maintainLdapGroupMembership\",\"displayName\":\"Maintain LDAP Group Membership\",\"helpMessage\":\"When enabled and a user is renamed or deleted, update any LDAP groups to which the user belongs to reflect the new name. Otherwise, the LDAP resource must maintain referential integrity with respect to group membership.\",\"type\":\"boolean\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"true\"]},{\"schema\":{\"name\":\"host\",\"displayName\":\"Host\",\"helpMessage\":\"The name or IP address of the host where the LDAP server is running.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"localhost\"]},{\"schema\":{\"name\":\"passwordHashAlgorithm\",\"displayName\":\"Password Hash Algorithm\",\"helpMessage\":\"Indicates the algorithm that the Identity system should use to hash the password. Currently supported values are SSHA, SHA, SSHA1, and SHA1. A blank value indicates that the system will not hash passwords. This will cause cleartext passwords to be stored in LDAP unless the LDAP server performs the hash (Netscape Directory Server and iPlanet Directory Server do).\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"SHA\"]},{\"schema\":{\"name\":\"port\",\"displayName\":\"TCP Port\",\"helpMessage\":\"TCP/IP port number used to communicate with the LDAP server.\",\"type\":\"int\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[1389]},{\"schema\":{\"name\":\"vlvSortAttribute\",\"displayName\":\"VLV Sort Attribute\",\"helpMessage\":\"Specify the sort attribute to use for VLV indexes on the resource.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[]},{\"schema\":{\"name\":\"statusManagementClass\",\"displayName\":\"Status management class \",\"helpMessage\":\"Class to be used to manage enabled/disabled status. If no class is specified then identity status management wont be possible.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"net.tirasa.connid.bundles.ldap.commons.AttributeStatusManagement\"]},{\"schema\":{\"name\":\"accountObjectClasses\",\"displayName\":\"Account Object Classes\",\"helpMessage\":\"The object class or classes that will be used when creating new user objects in the LDAP tree. When entering more than one object class, each entry should be on its own line; do not use commas or semi-colons to separate multiple object classes. Some object classes may require that you specify all object classes in the class hierarchy.\",\"type\":\"[Ljava.lang.String;\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"inetOrgPerson\"]},{\"schema\":{\"name\":\"accountUserNameAttributes\",\"displayName\":\"Account User Name Attributes\",\"helpMessage\":\"Attribute or attributes which holds the account user name. They will be used when authenticating to find the LDAP entry for the user name to authenticate.\",\"type\":\"[Ljava.lang.String;\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"uid\"]},{\"schema\":{\"name\":\"baseContextsToSynchronize\",\"displayName\":\"Base Contexts to Synchronize\",\"helpMessage\":\"One or more starting points in the LDAP tree that will be used to determine if a change should be synchronized. The base contexts attribute will be used to synchronize a change if this property is not set.\",\"type\":\"[Ljava.lang.String;\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"ou=people,o=isp\",\"ou=groups,o=isp\"]},{\"schema\":{\"name\":\"accountSynchronizationFilter\",\"displayName\":\"LDAP Filter for Accounts to Synchronize\",\"helpMessage\":\"An optional LDAP filter for the objects to synchronize. Because the change log is for all objects, this filter updates only objects that match the specified filter. If you specify a filter, an object will be synchronized only if it matches the filter and includes a synchronized object class.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[]},{\"schema\":{\"name\":\"removeLogEntryObjectClassFromFilter\",\"displayName\":\"Remove Log Entry Object Class from Filter\",\"helpMessage\":\"If this property is set (the default), the filter used to fetch change log entries does not contain the \\\"changeLogEntry\\\" object class, expecting that there are no entries of other object types in the change log.\",\"type\":\"boolean\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"false\"]},{\"schema\":{\"name\":\"passwordDecryptionKey\",\"displayName\":\"Password Decryption Key\",\"helpMessage\":\"The key to decrypt passwords with when performing password synchronization.\",\"type\":\"org.identityconnectors.common.security.GuardedByteArray\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[]},{\"schema\":{\"name\":\"readSchema\",\"displayName\":\"Read Schema\",\"helpMessage\":\"If true, the connector will read the schema from the server. If false, the connector will provide a default schema based on the object classes in the configuration. This property must be true in order to use extended object classes.\",\"type\":\"boolean\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"false\"]},{\"schema\":{\"name\":\"ssl\",\"displayName\":\"SSL\",\"helpMessage\":\"Select the check box to connect to the LDAP server using SSL.\",\"type\":\"boolean\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"false\"]},{\"schema\":{\"name\":\"passwordAttributeToSynchronize\",\"displayName\":\"Password Attribute to Synchronize\",\"helpMessage\":\"The name of the password attribute to synchronize when performing password synchronization.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[]},{\"schema\":{\"name\":\"accountSearchFilter\",\"displayName\":\"LDAP Filter for Retrieving Accounts\",\"helpMessage\":\"An optional LDAP filter to control which accounts are returned from the LDAP resource. If no filter is specified, only accounts that include all specified object classes are returned.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"uid=*\"]},{\"schema\":{\"name\":\"passwordDecryptionInitializationVector\",\"displayName\":\"Password Decryption Initialization Vector\",\"helpMessage\":\"The initialization vector to decrypt passwords with when performing password synchronization.\",\"type\":\"org.identityconnectors.common.security.GuardedByteArray\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[]},{\"schema\":{\"name\":\"groupMemberAttribute\",\"displayName\":\"Group Member Attribute\",\"helpMessage\":\"The name of the group attribute that will be updated with the distinguished name of the user when the user is added to the group.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[]},{\"schema\":{\"name\":\"failover\",\"displayName\":\"Failover Servers\",\"helpMessage\":\"List all servers that should be used for failover in case the preferred server fails. If the preferred server fails, JNDI will connect to the next available server in the list. List all servers in the form of \\\"ldap://ldap.example.com:389/\\\", which follows the standard LDAP v3 URLs described in RFC 2255. Only the host and port parts of the URL are relevant in this setting.\",\"type\":\"[Ljava.lang.String;\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[]},{\"schema\":{\"name\":\"modifiersNamesToFilterOut\",\"displayName\":\"Filter Out Changes By\",\"helpMessage\":\"The names (DNs) of directory administrators to filter from the changes. Changes with the attribute \\\"modifiersName\\\" that match entries in this list will be filtered out. The standard value is the administrator name used by this adapter, to prevent loops. Entries should be of the format \\\"cn=Directory Manager\\\".\",\"type\":\"[Ljava.lang.String;\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[]},{\"schema\":{\"name\":\"groupNameAttributes\",\"displayName\":\"Group Name Attributes\",\"helpMessage\":\"Attribute or attributes which holds the group name.\",\"type\":\"[Ljava.lang.String;\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"cn\"]},{\"schema\":{\"name\":\"uidAttribute\",\"displayName\":\"Uid Attribute\",\"helpMessage\":\"The name of the LDAP attribute which is mapped to the Uid attribute.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"cn\"]},{\"schema\":{\"name\":\"respectResourcePasswordPolicyChangeAfterReset\",\"displayName\":\"Respect Resource Password Policy Change-After-Reset\",\"helpMessage\":\"When this resource is specified in a Login Module (i.e., this resource is a pass-through authentication target) and the resource password policy is configured for change-after-reset, a user whose resource account password has been administratively reset will be required to change that password after successfully authenticating.\",\"type\":\"boolean\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"false\"]},{\"schema\":{\"name\":\"filterWithOrInsteadOfAnd\",\"displayName\":\"Filter with Or Instead of And\",\"helpMessage\":\"Normally the the filter used to fetch change log entries is an and-based filter retrieving an interval of change entries. If this property is set, the filter will or together the required change numbers instead.\",\"type\":\"boolean\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"false\"]},{\"schema\":{\"name\":\"principal\",\"displayName\":\"Principal\",\"helpMessage\":\"The distinguished name with which to authenticate to the LDAP server.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"uid=admin,ou=system\"]},{\"schema\":{\"name\":\"changeLogBlockSize\",\"displayName\":\"Change Log Block Size\",\"helpMessage\":\"The number of change log entries to fetch per query.\",\"type\":\"int\",\"required\":true,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[100]},{\"schema\":{\"name\":\"baseContexts\",\"displayName\":\"Base Contexts\",\"helpMessage\":\"One or more starting points in the LDAP tree that will be used when searching the tree. Searches are performed when discovering users from the LDAP server or when looking for the groups of which a user is a member.\",\"type\":\"[Ljava.lang.String;\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"ou=people,o=isp\",\"ou=groups,o=isp\"]},{\"schema\":{\"name\":\"passwordAttribute\",\"displayName\":\"Password Attribute\",\"helpMessage\":\"The name of the LDAP attribute which holds the password. When changing an user password, the new password is set to this attribute.\",\"type\":\"java.lang.String\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"userpassword\"]},{\"schema\":{\"name\":\"changeNumberAttribute\",\"displayName\":\"Change Number Attribute\",\"helpMessage\":\"The name of the change number attribute in the change log entry.\",\"type\":\"java.lang.String\",\"required\":true,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"changeNumber\"]},{\"schema\":{\"name\":\"objectClassesToSynchronize\",\"displayName\":\"Object Classes to Synchronize\",\"helpMessage\":\"The object classes to synchronize. The change log is for all objects; this filters updates to just the listed object classes. You should not list the superclasses of an object class unless you intend to synchronize objects with any of the superclass values. For example, if only \\\"inetOrgPerson\\\" objects should be synchronized, but the superclasses of \\\"inetOrgPerson\\\" (\\\"person\\\", \\\"organizationalperson\\\" and \\\"top\\\") should be filtered out, then list only \\\"inetOrgPerson\\\" here. All objects in LDAP are subclassed from \\\"top\\\". For this reason, you should never list \\\"top\\\", otherwise no object would be filtered.\",\"type\":\"[Ljava.lang.String;\",\"required\":true,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"inetOrgPerson\",\"groupOfUniqueNames\"]},{\"schema\":{\"name\":\"credentials\",\"displayName\":\"Password\",\"helpMessage\":\"Password for the principal.\",\"type\":\"org.identityconnectors.common.security.GuardedString\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"secret\"]},{\"schema\":{\"name\":\"attributesToSynchronize\",\"displayName\":\"Attributes to Synchronize\",\"helpMessage\":\"The names of the attributes to synchronize. This ignores updates from the change log if they do not update any of the named attributes. For example, if only \\\"department\\\" is listed, then only changes that affect \\\"department\\\" will be processed. All other updates are ignored. If blank (the default), then all changes are processed.\",\"type\":\"[Ljava.lang.String;\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[]},{\"schema\":{\"name\":\"maintainPosixGroupMembership\",\"displayName\":\"Maintain POSIX Group Membership\",\"helpMessage\":\"When enabled and a user is renamed or deleted, update any POSIX groups to which the user belongs to reflect the new name. Otherwise, the LDAP resource must maintain referential integrity with respect to group membership.\",\"type\":\"boolean\",\"required\":false,\"order\":0,\"confidential\":false,\"defaultValues\":null},\"overridable\":false,\"values\":[\"truemaintainLdapGroupMembership\"]}]''\n                capabilities=''[\"CREATE\",\"UPDATE\",\"DELETE\",\"SEARCH\"]''/>\n\n  <SyncopeRole id=\"GROUP_OWNER\" entitlements=''[\"USER_SEARCH\",\"USER_READ\",\"USER_CREATE\",\"USER_UPDATE\",\"USER_DELETE\",\"ANYTYPECLASS_READ\",\"ANYTYPE_LIST\",\"ANYTYPECLASS_LIST\",\"RELATIONSHIPTYPE_LIST\",\"ANYTYPE_READ\",\"REALM_SEARCH\",\"GROUP_SEARCH\",\"GROUP_READ\",\"GROUP_UPDATE\",\"GROUP_DELETE\"]''/>\n</dataset>\n","keymasterConfParams":"{\n  \"password.cipher.algorithm\": \"SHA1\",\n  \"token.length\": 256,\n  \"token.expireTime\": 60,\n  \"selfRegistration.allowed\": true,\n  \"passwordReset.allowed\": true,\n  \"passwordReset.securityQuestion\": true,\n  \"mfa.enabled\": false,\n  \"authentication.attributes\": [\"username\"],\n  \"authentication.statuses\": [\"created\", \"active\"],\n  \"log.lastlogindate\": true,\n  \"jwt.lifetime.minutes\": 120,\n  \"connector.conf.history.size\": 10,\n  \"resource.conf.history.size\": 10\n}\n","deployed":true,"jdbcDriver":"org.postgresql.Driver","jdbcURL":"jdbc:postgresql://localhost:5432/syncopetwo?stringtype=unspecified","dbSchema":null,"dbUsername":"syncopetwo","dbPassword":"syncopetwo","transactionIsolation":"TRANSACTION_READ_COMMITTED","poolMaxActive":20,"poolMinIdle":5,"orm":"META-INF/spring-orm.xml","databasePlatform":"org.apache.openjpa.jdbc.sql.PostgresDictionary"}');


--
-- Data for Name: syncopegroup; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncopegroup VALUES ('37d15e4c-cdc1-460b-a591-8505c8133806', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'root', '[{"schema": "icon", "values": [{"stringValue": "niceIcon"}]}, {"schema": "show", "values": [{"booleanValue": true}]}, {"schema": "rderived_sx", "values": [{"stringValue": "sx"}]}, {"schema": "rderived_dx", "values": [{"stringValue": "dx"}]}]', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('b1f7c12d-ec83-441f-a50e-1691daaedf3b', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'child', '[{"schema": "icon", "values": [{"stringValue": "badIcon"}]}]', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('29f96485-729e-4d31-88a1-6fc60e4677f3', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'citizen', NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('8fb2d51e-c605-4e80-a72b-13ffecf1aa9a', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'employee', '[{"schema": "icon", "values": [{"stringValue": "icon4"}]}]', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('a3c1a693-a6be-483f-a2b3-5cfec146f4bf', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'secretary', NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('ebf97068-aa4b-4a85-9f01-680e8c4cf227', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'director', '[{"schema": "icon", "values": [{"stringValue": "icon6"}]}]', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', '823074dc-d280-436d-a7dd-07399fae48ec');
INSERT INTO public.syncopegroup VALUES ('bf825fe1-7320-4a54-bd64-143b5c18ab97', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'managingDirector', NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('f779c0d4-633b-4be5-8f57-32eb478a3ca5', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'otherchild', NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('0cbcabd2-4410-4b6b-8f05-a052b451d18f', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'groupForWorkflowApproval', NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('b8d38784-57e7-4595-859a-076222644b55', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'managingConsultant', NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('268fed79-f440-4390-9435-b273768eb5d6', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'groupForWorkflowOptIn', NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('0626100b-a4ba-4e00-9971-86fad52a6216', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'aGroupForPropagation', '[{"schema": "title", "values": [{"stringValue": "r12"}]}]', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('ba9ed509-b1f5-48ab-a334-c8530a6422dc', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'bGroupForPropagation', '[{"schema": "title", "values": [{"stringValue": "r13"}]}]', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('ece66293-8f31-4a84-8e8d-23da36e70846', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'artDirector', NULL, NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL);
INSERT INTO public.syncopegroup VALUES ('034740a9-fa10-453b-af37-dc7897e98fb1', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'additional', NULL, NULL, 'c5b75db1-fce7-470f-b780-3b9934d82a9d', NULL);
INSERT INTO public.syncopegroup VALUES ('e7ff94e8-19c9-4f0a-b8b7-28327edbf6ed', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, 'fake', NULL, NULL, '722f3d84-9c2b-4525-8f6e-e4b82c55a36c', NULL);


--
-- Data for Name: syncopegroup_anytypeclass; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncopegroup_anytypeclass VALUES ('0626100b-a4ba-4e00-9971-86fad52a6216', 'csv');
INSERT INTO public.syncopegroup_anytypeclass VALUES ('ba9ed509-b1f5-48ab-a334-c8530a6422dc', 'csv');


--
-- Data for Name: syncopegroup_externalresource; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncopegroup_externalresource VALUES ('29f96485-729e-4d31-88a1-6fc60e4677f3', 'ws-target-resource-list-mappings-1');
INSERT INTO public.syncopegroup_externalresource VALUES ('f779c0d4-633b-4be5-8f57-32eb478a3ca5', 'ws-target-resource-2');
INSERT INTO public.syncopegroup_externalresource VALUES ('29f96485-729e-4d31-88a1-6fc60e4677f3', 'ws-target-resource-list-mappings-2');
INSERT INTO public.syncopegroup_externalresource VALUES ('bf825fe1-7320-4a54-bd64-143b5c18ab97', 'ws-target-resource-nopropagation');
INSERT INTO public.syncopegroup_externalresource VALUES ('b8d38784-57e7-4595-859a-076222644b55', 'ws-target-resource-nopropagation3');
INSERT INTO public.syncopegroup_externalresource VALUES ('0626100b-a4ba-4e00-9971-86fad52a6216', 'resource-csv');
INSERT INTO public.syncopegroup_externalresource VALUES ('ba9ed509-b1f5-48ab-a334-c8530a6422dc', 'resource-csv');


--
-- Data for Name: syncoperole; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncoperole VALUES ('User reviewer', NULL, '["USER_READ","USER_LIST","USER_SEARCH","ANYTYPE_LIST","ANYTYPE_READ","ANYTYPECLASS_LIST","ANYTYPECLASS_READ"]');
INSERT INTO public.syncoperole VALUES ('User manager', NULL, '["USER_READ","USER_LIST","USER_SEARCH","ANYTYPE_LIST","ANYTYPE_READ","ANYTYPECLASS_LIST","ANYTYPECLASS_READ","USER_REQUEST_FORM_LIST","USER_REQUEST_FORM_CLAIM","USER_REQUEST_FORM_SUBMIT"]');
INSERT INTO public.syncoperole VALUES ('Other', NULL, '["SCHEMA_READ","GROUP_READ","USER_REQUEST_FORM_CLAIM"]');
INSERT INTO public.syncoperole VALUES ('Search for realm evenTwo', NULL, '["USER_READ","USER_SEARCH"]');
INSERT INTO public.syncoperole VALUES ('Connector and Resource for realm evenTwo', NULL, '["CONNECTOR_READ","CONNECTOR_UPDATE","CONNECTOR_DELETE","CONNECTOR_LIST","RESOURCE_READ","RESOURCE_UPDATE","RESOURCE_DELETE","RESOURCE_LIST"]');


--
-- Data for Name: syncoperole_realm; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncoperole_realm VALUES ('User reviewer', '722f3d84-9c2b-4525-8f6e-e4b82c55a36c');
INSERT INTO public.syncoperole_realm VALUES ('User reviewer', 'c5b75db1-fce7-470f-b780-3b9934d82a9d');
INSERT INTO public.syncoperole_realm VALUES ('User manager', 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28');
INSERT INTO public.syncoperole_realm VALUES ('Other', '722f3d84-9c2b-4525-8f6e-e4b82c55a36c');
INSERT INTO public.syncoperole_realm VALUES ('Search for realm evenTwo', '0679e069-7355-4b20-bd11-a5a0a5453c7c');
INSERT INTO public.syncoperole_realm VALUES ('Connector and Resource for realm evenTwo', '0679e069-7355-4b20-bd11-a5a0a5453c7c');


--
-- Data for Name: syncopeschema; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncopeschema VALUES ('fullname', NULL);
INSERT INTO public.syncopeschema VALUES ('userId', NULL);
INSERT INTO public.syncopeschema VALUES ('loginDate', NULL);
INSERT INTO public.syncopeschema VALUES ('firstname', '{"en":"Firstname","it":"Nome","pt_BR":"Nome"}');
INSERT INTO public.syncopeschema VALUES ('surname', '{"en":"Surname","it":"Cognome"}');
INSERT INTO public.syncopeschema VALUES ('ctype', NULL);
INSERT INTO public.syncopeschema VALUES ('email', NULL);
INSERT INTO public.syncopeschema VALUES ('activationDate', NULL);
INSERT INTO public.syncopeschema VALUES ('uselessReadonly', NULL);
INSERT INTO public.syncopeschema VALUES ('cool', NULL);
INSERT INTO public.syncopeschema VALUES ('gender', NULL);
INSERT INTO public.syncopeschema VALUES ('dd', NULL);
INSERT INTO public.syncopeschema VALUES ('aLong', NULL);
INSERT INTO public.syncopeschema VALUES ('makeItDouble', NULL);
INSERT INTO public.syncopeschema VALUES ('obscure', NULL);
INSERT INTO public.syncopeschema VALUES ('photo', NULL);
INSERT INTO public.syncopeschema VALUES ('csvuserid', NULL);
INSERT INTO public.syncopeschema VALUES ('cn', NULL);
INSERT INTO public.syncopeschema VALUES ('noschema', NULL);
INSERT INTO public.syncopeschema VALUES ('info', NULL);
INSERT INTO public.syncopeschema VALUES ('icon', NULL);
INSERT INTO public.syncopeschema VALUES ('show', NULL);
INSERT INTO public.syncopeschema VALUES ('rderived_sx', NULL);
INSERT INTO public.syncopeschema VALUES ('rderived_dx', NULL);
INSERT INTO public.syncopeschema VALUES ('title', NULL);
INSERT INTO public.syncopeschema VALUES ('originalName', NULL);
INSERT INTO public.syncopeschema VALUES ('rderiveddata', NULL);
INSERT INTO public.syncopeschema VALUES ('displayProperty', NULL);
INSERT INTO public.syncopeschema VALUES ('rderToBePropagated', NULL);
INSERT INTO public.syncopeschema VALUES ('rderivedschema', NULL);
INSERT INTO public.syncopeschema VALUES ('subscriptionDate', NULL);
INSERT INTO public.syncopeschema VALUES ('mderived_sx', NULL);
INSERT INTO public.syncopeschema VALUES ('mderived_dx', NULL);
INSERT INTO public.syncopeschema VALUES ('postalAddress', NULL);
INSERT INTO public.syncopeschema VALUES ('mderiveddata', NULL);
INSERT INTO public.syncopeschema VALUES ('mderToBePropagated', NULL);
INSERT INTO public.syncopeschema VALUES ('model', NULL);
INSERT INTO public.syncopeschema VALUES ('location', NULL);


--
-- Data for Name: syncopeuser; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncopeuser VALUES ('1417acbe-cbf6-4277-9372-e75e04f97000', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', 'active', NULL, 'SHA1', NULL, NULL, NULL, 0, '5baa61e4c9b93f3f0682250b6cf8331b7ee68fd8', NULL, '[{"schema": "ctype", "values": [{"stringValue": "G"}]}, {"schema": "firstname", "values": [{"stringValue": "Gioacchino"}]}, {"schema": "surname", "values": [{"stringValue": "Rossini"}]}, {"schema": "loginDate", "values": [{"dateValue": "2009-05-26T00:00:00+02:00"}, {"dateValue": "2010-05-26T00:00:00+02:00"}]}, {"schema": "fullname", "uniqueValue": {"stringValue": "Gioacchino Rossini"}}, {"schema": "userId", "uniqueValue": {"stringValue": "rossini@apache.org"}}]', NULL, 0, NULL, NULL, 'rossini', NULL, 'c5b75db1-fce7-470f-b780-3b9934d82a9d', NULL, NULL);
INSERT INTO public.syncopeuser VALUES ('74cd8ece-715a-44a4-a736-e17b46c4e7e6', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', 'active', NULL, 'SHA1', NULL, NULL, NULL, 0, '5baa61e4c9b93f3f0682250b6cf8331b7ee68fd8', NULL, '[{"schema": "firstname", "values": [{"stringValue": "Giuseppe"}]}, {"schema": "surname", "values": [{"stringValue": "Verdi"}]}, {"schema": "email", "values": [{"stringValue": "verdi@syncope.org"}]}, {"schema": "fullname", "uniqueValue": {"stringValue": "Giuseppe Verdi"}}, {"schema": "userId", "uniqueValue": {"stringValue": "verdi@apache.org"}}]', NULL, 0, NULL, NULL, 'verdi', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL, NULL);
INSERT INTO public.syncopeuser VALUES ('b3cbc78d-32e6-4bd4-92e0-bbe07566a2ee', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', 'active', NULL, 'SHA1', NULL, NULL, NULL, 0, '5baa61e4c9b93f3f0682250b6cf8331b7ee68fd8', NULL, '[{"schema": "firstname", "values": [{"stringValue": "Antonio"}]}, {"schema": "surname", "values": [{"stringValue": "Vivaldi"}]}, {"schema": "email", "values": [{"stringValue": "vivaldi@syncope.org"}]}, {"schema": "ctype", "values": [{"stringValue": "F"}]}, {"schema": "fullname", "uniqueValue": {"stringValue": "Antonio Vivaldi"}}, {"schema": "userId", "uniqueValue": {"stringValue": "vivaldi@apache.org"}}]', NULL, 0, NULL, NULL, 'vivaldi', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL, NULL);
INSERT INTO public.syncopeuser VALUES ('c9b2dec2-00a7-4855-97c0-d854842b4b24', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', 'active', NULL, 'SHA1', NULL, '2016-03-03 14:21:22+00', NULL, 0, '5baa61e4c9b93f3f0682250b6cf8331b7ee68fd8', NULL, '[{"schema": "firstname", "values": [{"stringValue": "Vincenzo"}]}, {"schema": "surname", "values": [{"stringValue": "Bellini"}]}, {"schema": "loginDate", "values": [{"dateValue": "2009-06-24T00:00:00+02:00"}]}, {"schema": "cool", "values": [{"booleanValue": true}]}, {"schema": "gender", "values": [{"stringValue": "M"}]}, {"schema": "fullname", "uniqueValue": {"stringValue": "Vincenzo Bellini"}}, {"schema": "userId", "uniqueValue": {"stringValue": "bellini@apache.org"}}]', NULL, 0, NULL, NULL, 'bellini', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL, NULL);
INSERT INTO public.syncopeuser VALUES ('823074dc-d280-436d-a7dd-07399fae48ec', NULL, '2010-10-20 10:00:00+00', 'admin', NULL, '2010-10-20 10:00:00+00', 'admin', 'active', NULL, 'SHA1', NULL, NULL, NULL, 0, '5baa61e4c9b93f3f0682250b6cf8331b7ee68fd8', NULL, '[{"schema": "firstname", "values": [{"stringValue": "Giacomo"}]}, {"schema": "surname", "values": [{"stringValue": "Puccini"}]}, {"schema": "fullname", "uniqueValue": {"stringValue": "Giacomo Puccini"}}, {"schema": "userId", "uniqueValue": {"stringValue": "puccini@apache.org"}}]', NULL, 0, NULL, NULL, 'puccini', NULL, 'e4c28e7a-9dbf-4ee7-9441-93812a0d4a28', NULL, NULL);


--
-- Data for Name: syncopeuser_anytypeclass; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: syncopeuser_externalresource; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncopeuser_externalresource VALUES ('1417acbe-cbf6-4277-9372-e75e04f97000', 'resource-testdb2');
INSERT INTO public.syncopeuser_externalresource VALUES ('b3cbc78d-32e6-4bd4-92e0-bbe07566a2ee', 'ws-target-resource-delete');
INSERT INTO public.syncopeuser_externalresource VALUES ('b3cbc78d-32e6-4bd4-92e0-bbe07566a2ee', 'ws-target-resource-2');
INSERT INTO public.syncopeuser_externalresource VALUES ('b3cbc78d-32e6-4bd4-92e0-bbe07566a2ee', 'ws-target-resource-1');
INSERT INTO public.syncopeuser_externalresource VALUES ('823074dc-d280-436d-a7dd-07399fae48ec', 'resource-testdb2');


--
-- Data for Name: syncopeuser_syncoperole; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.syncopeuser_syncoperole VALUES ('1417acbe-cbf6-4277-9372-e75e04f97000', 'Other');
INSERT INTO public.syncopeuser_syncoperole VALUES ('c9b2dec2-00a7-4855-97c0-d854842b4b24', 'User reviewer');
INSERT INTO public.syncopeuser_syncoperole VALUES ('c9b2dec2-00a7-4855-97c0-d854842b4b24', 'User manager');
INSERT INTO public.syncopeuser_syncoperole VALUES ('823074dc-d280-436d-a7dd-07399fae48ec', 'Search for realm evenTwo');
INSERT INTO public.syncopeuser_syncoperole VALUES ('823074dc-d280-436d-a7dd-07399fae48ec', 'Connector and Resource for realm evenTwo');


--
-- Data for Name: ticketexpirationpolicy; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: umembership; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.umembership VALUES ('3d5e91f6-305e-45f9-ad30-4897d3d43bd9', '1417acbe-cbf6-4277-9372-e75e04f97000', '37d15e4c-cdc1-460b-a591-8505c8133806');
INSERT INTO public.umembership VALUES ('d53f7657-2b22-4e10-a2cd-c3379a4d1a31', '74cd8ece-715a-44a4-a736-e17b46c4e7e6', '37d15e4c-cdc1-460b-a591-8505c8133806');
INSERT INTO public.umembership VALUES ('8e42a132-55ae-4860-bebd-2ca00ba5e959', '74cd8ece-715a-44a4-a736-e17b46c4e7e6', 'b1f7c12d-ec83-441f-a50e-1691daaedf3b');
INSERT INTO public.umembership VALUES ('40e409a4-d870-4792-b820-30668f1269b9', 'c9b2dec2-00a7-4855-97c0-d854842b4b24', 'bf825fe1-7320-4a54-bd64-143b5c18ab97');
INSERT INTO public.umembership VALUES ('6d8a7dc0-d4bc-4b7e-b058-abcd3df28f28', '1417acbe-cbf6-4277-9372-e75e04f97000', 'f779c0d4-633b-4be5-8f57-32eb478a3ca5');
INSERT INTO public.umembership VALUES ('34f2d776-58b1-4640-8e64-e979b4242a18', '74cd8ece-715a-44a4-a736-e17b46c4e7e6', '29f96485-729e-4d31-88a1-6fc60e4677f3');
INSERT INTO public.umembership VALUES ('8cfb78fc-d0e7-4f08-a0ae-d7abf3223b6f', '823074dc-d280-436d-a7dd-07399fae48ec', 'ece66293-8f31-4a84-8e8d-23da36e70846');


--
-- Data for Name: urelationship; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.urelationship VALUES ('ca20ffca-1305-442f-be9a-3723a0cd88ca', 'c9b2dec2-00a7-4855-97c0-d854842b4b24', 'fc6dbc3a-6c07-4965-8781-921e7401a4a5', 'neighborhood');


--
-- Data for Name: waconfigentry; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Name: accesspolicy accesspolicy_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.accesspolicy
    ADD CONSTRAINT accesspolicy_pkey PRIMARY KEY (id);


--
-- Name: accesstoken accesstoken_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.accesstoken
    ADD CONSTRAINT accesstoken_pkey PRIMARY KEY (id);


--
-- Name: accountpolicy accountpolicy_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.accountpolicy
    ADD CONSTRAINT accountpolicy_pkey PRIMARY KEY (id);


--
-- Name: amembership amembership_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.amembership
    ADD CONSTRAINT amembership_pkey PRIMARY KEY (id);


--
-- Name: anyabout anyabout_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyabout
    ADD CONSTRAINT anyabout_pkey PRIMARY KEY (id);


--
-- Name: anyobject anyobject_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject
    ADD CONSTRAINT anyobject_pkey PRIMARY KEY (id);


--
-- Name: anytemplatelivesynctask anytemplatelivesynctask_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplatelivesynctask
    ADD CONSTRAINT anytemplatelivesynctask_pkey PRIMARY KEY (id);


--
-- Name: anytemplatepulltask anytemplatepulltask_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplatepulltask
    ADD CONSTRAINT anytemplatepulltask_pkey PRIMARY KEY (id);


--
-- Name: anytemplaterealm anytemplaterealm_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplaterealm
    ADD CONSTRAINT anytemplaterealm_pkey PRIMARY KEY (id);


--
-- Name: anytype anytype_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytype
    ADD CONSTRAINT anytype_pkey PRIMARY KEY (id);


--
-- Name: anytypeclass anytypeclass_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytypeclass
    ADD CONSTRAINT anytypeclass_pkey PRIMARY KEY (id);


--
-- Name: arelationship arelationship_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.arelationship
    ADD CONSTRAINT arelationship_pkey PRIMARY KEY (id);


--
-- Name: attrreleasepolicy attrreleasepolicy_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attrreleasepolicy
    ADD CONSTRAINT attrreleasepolicy_pkey PRIMARY KEY (id);


--
-- Name: attrrepo attrrepo_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attrrepo
    ADD CONSTRAINT attrrepo_pkey PRIMARY KEY (id);


--
-- Name: auditconf auditconf_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auditconf
    ADD CONSTRAINT auditconf_pkey PRIMARY KEY (id);


--
-- Name: auditevent auditevent_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auditevent
    ADD CONSTRAINT auditevent_pkey PRIMARY KEY (id);


--
-- Name: authmodule authmodule_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.authmodule
    ADD CONSTRAINT authmodule_pkey PRIMARY KEY (id);


--
-- Name: authpolicy authpolicy_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.authpolicy
    ADD CONSTRAINT authpolicy_pkey PRIMARY KEY (id);


--
-- Name: authprofile authprofile_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.authprofile
    ADD CONSTRAINT authprofile_pkey PRIMARY KEY (id);


--
-- Name: casspclientapp casspclientapp_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.casspclientapp
    ADD CONSTRAINT casspclientapp_pkey PRIMARY KEY (id);


--
-- Name: confparam confparam_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.confparam
    ADD CONSTRAINT confparam_pkey PRIMARY KEY (id);


--
-- Name: conninstance conninstance_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conninstance
    ADD CONSTRAINT conninstance_pkey PRIMARY KEY (id);


--
-- Name: delegation delegation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.delegation
    ADD CONSTRAINT delegation_pkey PRIMARY KEY (id);


--
-- Name: derschema derschema_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.derschema
    ADD CONSTRAINT derschema_pkey PRIMARY KEY (id);


--
-- Name: externalresource externalresource_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresource
    ADD CONSTRAINT externalresource_pkey PRIMARY KEY (id);


--
-- Name: fiqlquery fiqlquery_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fiqlquery
    ADD CONSTRAINT fiqlquery_pkey PRIMARY KEY (id);


--
-- Name: formpropertydef formpropertydef_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.formpropertydef
    ADD CONSTRAINT formpropertydef_pkey PRIMARY KEY (id);


--
-- Name: grelationship grelationship_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grelationship
    ADD CONSTRAINT grelationship_pkey PRIMARY KEY (id);


--
-- Name: grouptypeextension grouptypeextension_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grouptypeextension
    ADD CONSTRAINT grouptypeextension_pkey PRIMARY KEY (id);


--
-- Name: implementation implementation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.implementation
    ADD CONSTRAINT implementation_pkey PRIMARY KEY (id);


--
-- Name: inboundcorrelationruleentity inboundcorrelationruleentity_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inboundcorrelationruleentity
    ADD CONSTRAINT inboundcorrelationruleentity_pkey PRIMARY KEY (id);


--
-- Name: inboundpolicy inboundpolicy_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inboundpolicy
    ADD CONSTRAINT inboundpolicy_pkey PRIMARY KEY (id);


--
-- Name: jobstatus jobstatus_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.jobstatus
    ADD CONSTRAINT jobstatus_pkey PRIMARY KEY (id);


--
-- Name: linkedaccount linkedaccount_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.linkedaccount
    ADD CONSTRAINT linkedaccount_pkey PRIMARY KEY (id);


--
-- Name: livesynctask livesynctask_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctask
    ADD CONSTRAINT livesynctask_pkey PRIMARY KEY (id);


--
-- Name: livesynctaskexec livesynctaskexec_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctaskexec
    ADD CONSTRAINT livesynctaskexec_pkey PRIMARY KEY (id);


--
-- Name: macrotask macrotask_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotask
    ADD CONSTRAINT macrotask_pkey PRIMARY KEY (id);


--
-- Name: macrotaskcommand macrotaskcommand_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotaskcommand
    ADD CONSTRAINT macrotaskcommand_pkey PRIMARY KEY (id);


--
-- Name: macrotaskexec macrotaskexec_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotaskexec
    ADD CONSTRAINT macrotaskexec_pkey PRIMARY KEY (id);


--
-- Name: mailtemplate mailtemplate_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.mailtemplate
    ADD CONSTRAINT mailtemplate_pkey PRIMARY KEY (id);


--
-- Name: networkservice networkservice_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.networkservice
    ADD CONSTRAINT networkservice_pkey PRIMARY KEY (id);


--
-- Name: notification notification_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notification
    ADD CONSTRAINT notification_pkey PRIMARY KEY (id);


--
-- Name: notificationtask notificationtask_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notificationtask
    ADD CONSTRAINT notificationtask_pkey PRIMARY KEY (id);


--
-- Name: notificationtaskexec notificationtaskexec_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notificationtaskexec
    ADD CONSTRAINT notificationtaskexec_pkey PRIMARY KEY (id);


--
-- Name: oidcopentity oidcopentity_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcopentity
    ADD CONSTRAINT oidcopentity_pkey PRIMARY KEY (id);


--
-- Name: oidcrpclientapp oidcrpclientapp_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcrpclientapp
    ADD CONSTRAINT oidcrpclientapp_pkey PRIMARY KEY (id);


--
-- Name: passwordmanagement passwordmanagement_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.passwordmanagement
    ADD CONSTRAINT passwordmanagement_pkey PRIMARY KEY (id);


--
-- Name: passwordpolicy passwordpolicy_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.passwordpolicy
    ADD CONSTRAINT passwordpolicy_pkey PRIMARY KEY (id);


--
-- Name: plainschema plainschema_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.plainschema
    ADD CONSTRAINT plainschema_pkey PRIMARY KEY (id);


--
-- Name: propagationpolicy propagationpolicy_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.propagationpolicy
    ADD CONSTRAINT propagationpolicy_pkey PRIMARY KEY (id);


--
-- Name: propagationtask propagationtask_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.propagationtask
    ADD CONSTRAINT propagationtask_pkey PRIMARY KEY (id);


--
-- Name: propagationtaskexec propagationtaskexec_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.propagationtaskexec
    ADD CONSTRAINT propagationtaskexec_pkey PRIMARY KEY (id);


--
-- Name: pulltask pulltask_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltask
    ADD CONSTRAINT pulltask_pkey PRIMARY KEY (id);


--
-- Name: pulltaskexec pulltaskexec_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltaskexec
    ADD CONSTRAINT pulltaskexec_pkey PRIMARY KEY (id);


--
-- Name: pushcorrelationruleentity pushcorrelationruleentity_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushcorrelationruleentity
    ADD CONSTRAINT pushcorrelationruleentity_pkey PRIMARY KEY (id);


--
-- Name: pushpolicy pushpolicy_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushpolicy
    ADD CONSTRAINT pushpolicy_pkey PRIMARY KEY (id);


--
-- Name: pushtask pushtask_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtask
    ADD CONSTRAINT pushtask_pkey PRIMARY KEY (id);


--
-- Name: pushtaskexec pushtaskexec_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtaskexec
    ADD CONSTRAINT pushtaskexec_pkey PRIMARY KEY (id);


--
-- Name: realm realm_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT realm_pkey PRIMARY KEY (id);


--
-- Name: relationshiptype relationshiptype_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.relationshiptype
    ADD CONSTRAINT relationshiptype_pkey PRIMARY KEY (id);


--
-- Name: relationshiptypeextension relationshiptypeextension_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.relationshiptypeextension
    ADD CONSTRAINT relationshiptypeextension_pkey PRIMARY KEY (id);


--
-- Name: remediation remediation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.remediation
    ADD CONSTRAINT remediation_pkey PRIMARY KEY (id);


--
-- Name: report report_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.report
    ADD CONSTRAINT report_pkey PRIMARY KEY (id);


--
-- Name: reportexec reportexec_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reportexec
    ADD CONSTRAINT reportexec_pkey PRIMARY KEY (id);


--
-- Name: saml2idpentity saml2idpentity_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2idpentity
    ADD CONSTRAINT saml2idpentity_pkey PRIMARY KEY (id);


--
-- Name: saml2spclientapp saml2spclientapp_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2spclientapp
    ADD CONSTRAINT saml2spclientapp_pkey PRIMARY KEY (id);


--
-- Name: schedtask schedtask_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.schedtask
    ADD CONSTRAINT schedtask_pkey PRIMARY KEY (id);


--
-- Name: schedtaskexec schedtaskexec_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.schedtaskexec
    ADD CONSTRAINT schedtaskexec_pkey PRIMARY KEY (id);


--
-- Name: securityquestion securityquestion_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.securityquestion
    ADD CONSTRAINT securityquestion_pkey PRIMARY KEY (id);


--
-- Name: sraroute sraroute_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sraroute
    ADD CONSTRAINT sraroute_pkey PRIMARY KEY (id);


--
-- Name: syncopebatch syncopebatch_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopebatch
    ADD CONSTRAINT syncopebatch_pkey PRIMARY KEY (id);


--
-- Name: syncopedomain syncopedomain_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopedomain
    ADD CONSTRAINT syncopedomain_pkey PRIMARY KEY (id);


--
-- Name: syncopegroup syncopegroup_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup
    ADD CONSTRAINT syncopegroup_pkey PRIMARY KEY (id);


--
-- Name: syncoperole syncoperole_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncoperole
    ADD CONSTRAINT syncoperole_pkey PRIMARY KEY (id);


--
-- Name: syncopeschema syncopeschema_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeschema
    ADD CONSTRAINT syncopeschema_pkey PRIMARY KEY (id);


--
-- Name: syncopeuser syncopeuser_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser
    ADD CONSTRAINT syncopeuser_pkey PRIMARY KEY (id);


--
-- Name: ticketexpirationpolicy ticketexpirationpolicy_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ticketexpirationpolicy
    ADD CONSTRAINT ticketexpirationpolicy_pkey PRIMARY KEY (id);


--
-- Name: accountpolicyrule u_ccntyrl_policy_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.accountpolicyrule
    ADD CONSTRAINT u_ccntyrl_policy_id UNIQUE (policy_id, implementation_id);


--
-- Name: accesstoken u_ccsstkn_owner; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.accesstoken
    ADD CONSTRAINT u_ccsstkn_owner UNIQUE (owner);


--
-- Name: conninstance u_cnnntnc_displayname; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conninstance
    ADD CONSTRAINT u_cnnntnc_displayname UNIQUE (displayname);


--
-- Name: casspclientapp u_cssptpp_clientappid; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.casspclientapp
    ADD CONSTRAINT u_cssptpp_clientappid UNIQUE (clientappid);


--
-- Name: casspclientapp u_cssptpp_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.casspclientapp
    ADD CONSTRAINT u_cssptpp_name UNIQUE (name);


--
-- Name: casspclientapp u_cssptpp_serviceid; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.casspclientapp
    ADD CONSTRAINT u_cssptpp_serviceid UNIQUE (serviceid);


--
-- Name: oidcrpclientapp u_dcrptpp_clientappid; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcrpclientapp
    ADD CONSTRAINT u_dcrptpp_clientappid UNIQUE (clientappid);


--
-- Name: oidcrpclientapp u_dcrptpp_clientid; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcrpclientapp
    ADD CONSTRAINT u_dcrptpp_clientid UNIQUE (clientid);


--
-- Name: oidcrpclientapp u_dcrptpp_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcrpclientapp
    ADD CONSTRAINT u_dcrptpp_name UNIQUE (name);


--
-- Name: delegation u_dlgtion_delegating_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.delegation
    ADD CONSTRAINT u_dlgtion_delegating_id UNIQUE (delegating_id, delegated_id);


--
-- Name: fiqlquery u_fqlqury_owner_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fiqlquery
    ADD CONSTRAINT u_fqlqury_owner_id UNIQUE (owner_id, name);


--
-- Name: grelationship u_grltshp_type_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grelationship
    ADD CONSTRAINT u_grltshp_type_id UNIQUE (type_id, group_id, anyobject_id);


--
-- Name: grouptypeextension_class u_grptlss_typeextension_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grouptypeextension_class
    ADD CONSTRAINT u_grptlss_typeextension_id UNIQUE (typeextension_id, anytypeclass_id);


--
-- Name: grouptypeextension u_grptnsn_group_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grouptypeextension
    ADD CONSTRAINT u_grptnsn_group_id UNIQUE (group_id, anytype_id);


--
-- Name: linkedaccount u_lnkdcnt_connobjectkeyvalue; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.linkedaccount
    ADD CONSTRAINT u_lnkdcnt_connobjectkeyvalue UNIQUE (connobjectkeyvalue, resource_id);


--
-- Name: livesynctaskaction u_lvsyctn_task_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctaskaction
    ADD CONSTRAINT u_lvsyctn_task_id UNIQUE (task_id, implementation_id);


--
-- Name: livesynctask u_lvsytsk_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctask
    ADD CONSTRAINT u_lvsytsk_name UNIQUE (name);


--
-- Name: livesynctask u_lvsytsk_resource_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctask
    ADD CONSTRAINT u_lvsytsk_resource_id UNIQUE (resource_id);


--
-- Name: macrotask u_mcrotsk_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotask
    ADD CONSTRAINT u_mcrotsk_name UNIQUE (name);


--
-- Name: amembership u_mmbrshp_anyobject_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.amembership
    ADD CONSTRAINT u_mmbrshp_anyobject_id UNIQUE (anyobject_id, group_id);


--
-- Name: umembership u_mmbrshp_user_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.umembership
    ADD CONSTRAINT u_mmbrshp_user_id UNIQUE (user_id, group_id);


--
-- Name: inboundcorrelationruleentity u_nbndtty_inboundpolicy_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inboundcorrelationruleentity
    ADD CONSTRAINT u_nbndtty_inboundpolicy_id UNIQUE (inboundpolicy_id, anytype_id);


--
-- Name: networkservice u_ntwrrvc_type; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.networkservice
    ADD CONSTRAINT u_ntwrrvc_type UNIQUE (type, address);


--
-- Name: anyabout u_nyabout_notification_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyabout
    ADD CONSTRAINT u_nyabout_notification_id UNIQUE (notification_id, anytype_id);


--
-- Name: anyobject_anytypeclass u_nybjlss_anyobject_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject_anytypeclass
    ADD CONSTRAINT u_nybjlss_anyobject_id UNIQUE (anyobject_id, anytypeclass_id);


--
-- Name: anyobject_externalresource u_nybjsrc_anyobject_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject_externalresource
    ADD CONSTRAINT u_nybjsrc_anyobject_id UNIQUE (anyobject_id, resource_id);


--
-- Name: anyobject u_nyobjct_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject
    ADD CONSTRAINT u_nyobjct_name UNIQUE (name, type_id);


--
-- Name: anytemplaterealm u_nytmrlm_realm_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplaterealm
    ADD CONSTRAINT u_nytmrlm_realm_id UNIQUE (realm_id, anytype_id);


--
-- Name: anytemplatelivesynctask u_nytmtsk_livesynctask_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplatelivesynctask
    ADD CONSTRAINT u_nytmtsk_livesynctask_id UNIQUE (livesynctask_id, anytype_id);


--
-- Name: anytemplatepulltask u_nytmtsk_pulltask_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplatepulltask
    ADD CONSTRAINT u_nytmtsk_pulltask_id UNIQUE (pulltask_id, anytype_id);


--
-- Name: pulltaskaction u_plltctn_task_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltaskaction
    ADD CONSTRAINT u_plltctn_task_id UNIQUE (task_id, implementation_id);


--
-- Name: pushcorrelationruleentity u_pshctty_pushpolicy_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushcorrelationruleentity
    ADD CONSTRAINT u_pshctty_pushpolicy_id UNIQUE (pushpolicy_id, anytype_id);


--
-- Name: pushtaskaction u_pshtctn_task_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtaskaction
    ADD CONSTRAINT u_pshtctn_task_id UNIQUE (task_id, implementation_id);


--
-- Name: passwordpolicyrule u_psswyrl_policy_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.passwordpolicyrule
    ADD CONSTRAINT u_psswyrl_policy_id UNIQUE (policy_id, implementation_id);


--
-- Name: pulltask u_pulltsk_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltask
    ADD CONSTRAINT u_pulltsk_name UNIQUE (name);


--
-- Name: pushtask u_pushtsk_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtask
    ADD CONSTRAINT u_pushtsk_name UNIQUE (name);


--
-- Name: realm u_realm_fullpath; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT u_realm_fullpath UNIQUE (fullpath);


--
-- Name: realm u_realm_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT u_realm_name UNIQUE (name, parent_id);


--
-- Name: report u_report_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.report
    ADD CONSTRAINT u_report_name UNIQUE (name);


--
-- Name: realm_externalresource u_rlm_src_realm_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm_externalresource
    ADD CONSTRAINT u_rlm_src_realm_id UNIQUE (realm_id, resource_id);


--
-- Name: realmaction u_rlmcton_realm_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realmaction
    ADD CONSTRAINT u_rlmcton_realm_id UNIQUE (realm_id, implementation_id);


--
-- Name: relationshiptypeextension u_rltnnsn_relationshiptype_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.relationshiptypeextension
    ADD CONSTRAINT u_rltnnsn_relationshiptype_id UNIQUE (relationshiptype_id, anytype_id);


--
-- Name: arelationship u_rltnshp_type_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.arelationship
    ADD CONSTRAINT u_rltnshp_type_id UNIQUE (type_id, left_anyobject_id, right_anyobject_id);


--
-- Name: urelationship u_rltnshp_type_id1; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.urelationship
    ADD CONSTRAINT u_rltnshp_type_id1 UNIQUE (type_id, user_id, anyobject_id);


--
-- Name: reltypeextension_class u_rltylss_typeextension_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reltypeextension_class
    ADD CONSTRAINT u_rltylss_typeextension_id UNIQUE (typeextension_id, anytypeclass_id);


--
-- Name: schedtask u_schdtsk_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.schedtask
    ADD CONSTRAINT u_schdtsk_name UNIQUE (name);


--
-- Name: securityquestion u_scrtstn_content; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.securityquestion
    ADD CONSTRAINT u_scrtstn_content UNIQUE (content);


--
-- Name: saml2spclientapp u_sml2tpp_clientappid; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2spclientapp
    ADD CONSTRAINT u_sml2tpp_clientappid UNIQUE (clientappid);


--
-- Name: saml2spclientapp u_sml2tpp_entityid; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2spclientapp
    ADD CONSTRAINT u_sml2tpp_entityid UNIQUE (entityid);


--
-- Name: saml2spclientapp u_sml2tpp_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2spclientapp
    ADD CONSTRAINT u_sml2tpp_name UNIQUE (name);


--
-- Name: sraroute u_srroute_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sraroute
    ADD CONSTRAINT u_srroute_name UNIQUE (name);


--
-- Name: syncopegroup u_syncgrp_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup
    ADD CONSTRAINT u_syncgrp_name UNIQUE (name);


--
-- Name: syncopegroup_anytypeclass u_synclss_group_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup_anytypeclass
    ADD CONSTRAINT u_synclss_group_id UNIQUE (group_id, anytypeclass_id);


--
-- Name: syncopeuser_anytypeclass u_synclss_user_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser_anytypeclass
    ADD CONSTRAINT u_synclss_user_id UNIQUE (user_id, anytypeclass_id);


--
-- Name: syncopeuser_syncoperole u_syncprl_user_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser_syncoperole
    ADD CONSTRAINT u_syncprl_user_id UNIQUE (user_id, role_id);


--
-- Name: syncopeuser u_syncpsr_username; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser
    ADD CONSTRAINT u_syncpsr_username UNIQUE (username);


--
-- Name: syncoperole_realm u_syncrlm_role_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncoperole_realm
    ADD CONSTRAINT u_syncrlm_role_id UNIQUE (role_id, realm_id);


--
-- Name: syncopegroup_externalresource u_syncsrc_group_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup_externalresource
    ADD CONSTRAINT u_syncsrc_group_id UNIQUE (group_id, resource_id);


--
-- Name: syncopeuser_externalresource u_syncsrc_user_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser_externalresource
    ADD CONSTRAINT u_syncsrc_user_id UNIQUE (user_id, resource_id);


--
-- Name: authprofile u_uthprfl_owner; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.authprofile
    ADD CONSTRAINT u_uthprfl_owner UNIQUE (owner);


--
-- Name: externalresourcepropaction u_xtrnctn_resource_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresourcepropaction
    ADD CONSTRAINT u_xtrnctn_resource_id UNIQUE (resource_id, implementation_id);


--
-- Name: umembership umembership_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.umembership
    ADD CONSTRAINT umembership_pkey PRIMARY KEY (id);


--
-- Name: urelationship urelationship_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.urelationship
    ADD CONSTRAINT urelationship_pkey PRIMARY KEY (id);


--
-- Name: waconfigentry waconfigentry_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.waconfigentry
    ADD CONSTRAINT waconfigentry_pkey PRIMARY KEY (id);


--
-- Name: amembership_anyobjectindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX amembership_anyobjectindex ON public.amembership USING btree (anyobject_id);


--
-- Name: amembership_groupindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX amembership_groupindex ON public.amembership USING btree (group_id);


--
-- Name: anyobject_lower_name; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX anyobject_lower_name ON public.anyobject USING btree (type_id, lower((name)::text));


--
-- Name: anyobject_name; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX anyobject_name ON public.anyobject USING btree (type_id, name);


--
-- Name: anyobject_plainattrs_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX anyobject_plainattrs_idx ON public.anyobject USING gin (plainattrs jsonb_path_ops);


--
-- Name: anyobject_realm_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX anyobject_realm_id ON public.anyobject USING btree (realm_id);


--
-- Name: arelationship_anyobjectindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX arelationship_anyobjectindex ON public.arelationship USING btree (left_anyobject_id);


--
-- Name: arelationship_rightindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX arelationship_rightindex ON public.arelationship USING btree (right_anyobject_id);


--
-- Name: atpulltask_pulltaskindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX atpulltask_pulltaskindex ON public.anytemplatepulltask USING btree (pulltask_id);


--
-- Name: realm_fullpath_startswith; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX realm_fullpath_startswith ON public.realm USING gin (to_tsvector('english'::regconfig, (fullpath)::text));


--
-- Name: realm_parent_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX realm_parent_id ON public.realm USING btree (parent_id);


--
-- Name: realm_plainattrs_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX realm_plainattrs_idx ON public.realm USING gin (plainattrs jsonb_path_ops);


--
-- Name: syncopegroup_lower_name; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX syncopegroup_lower_name ON public.syncopegroup USING btree (lower((name)::text));


--
-- Name: syncopegroup_name; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX syncopegroup_name ON public.syncopegroup USING btree (name);


--
-- Name: syncopegroup_plainattrs_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX syncopegroup_plainattrs_idx ON public.syncopegroup USING gin (plainattrs jsonb_path_ops);


--
-- Name: syncopegroup_realm_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX syncopegroup_realm_id ON public.syncopegroup USING btree (realm_id);


--
-- Name: syncopeuser_lower_username; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX syncopeuser_lower_username ON public.syncopeuser USING btree (lower((username)::text));


--
-- Name: syncopeuser_plainattrs_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX syncopeuser_plainattrs_idx ON public.syncopeuser USING gin (plainattrs jsonb_path_ops);


--
-- Name: syncopeuser_realm_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX syncopeuser_realm_id ON public.syncopeuser USING btree (realm_id);


--
-- Name: syncopeuser_username; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX syncopeuser_username ON public.syncopeuser USING btree (username);


--
-- Name: task_executedindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX task_executedindex ON public.notificationtask USING btree (executed);


--
-- Name: taskexec1_taskidindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX taskexec1_taskidindex ON public.propagationtaskexec USING btree (task_id);


--
-- Name: taskexec2_taskidindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX taskexec2_taskidindex ON public.pulltaskexec USING btree (task_id);


--
-- Name: taskexec3_taskidindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX taskexec3_taskidindex ON public.pushtaskexec USING btree (task_id);


--
-- Name: taskexec4_taskidindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX taskexec4_taskidindex ON public.notificationtaskexec USING btree (task_id);


--
-- Name: taskexec5_taskidindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX taskexec5_taskidindex ON public.schedtaskexec USING btree (task_id);


--
-- Name: umembership_groupindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX umembership_groupindex ON public.umembership USING btree (group_id);


--
-- Name: umembership_userindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX umembership_userindex ON public.umembership USING btree (user_id);


--
-- Name: urelationship_leftindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX urelationship_leftindex ON public.urelationship USING btree (user_id);


--
-- Name: urelationship_rightindex; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX urelationship_rightindex ON public.urelationship USING btree (anyobject_id);


--
-- Name: accountpolicyrule accountpolicyrule_implementation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.accountpolicyrule
    ADD CONSTRAINT accountpolicyrule_implementation_id_fkey FOREIGN KEY (implementation_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: accountpolicyrule accountpolicyrule_policy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.accountpolicyrule
    ADD CONSTRAINT accountpolicyrule_policy_id_fkey FOREIGN KEY (policy_id) REFERENCES public.accountpolicy(id) DEFERRABLE;


--
-- Name: amembership amembership_anyobject_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.amembership
    ADD CONSTRAINT amembership_anyobject_id_fkey FOREIGN KEY (anyobject_id) REFERENCES public.anyobject(id) DEFERRABLE;


--
-- Name: amembership amembership_group_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.amembership
    ADD CONSTRAINT amembership_group_id_fkey FOREIGN KEY (group_id) REFERENCES public.syncopegroup(id) DEFERRABLE;


--
-- Name: anyabout anyabout_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyabout
    ADD CONSTRAINT anyabout_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: anyabout anyabout_notification_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyabout
    ADD CONSTRAINT anyabout_notification_id_fkey FOREIGN KEY (notification_id) REFERENCES public.notification(id) DEFERRABLE;


--
-- Name: anyobject_anytypeclass anyobject_anytypeclass_anyobject_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject_anytypeclass
    ADD CONSTRAINT anyobject_anytypeclass_anyobject_id_fkey FOREIGN KEY (anyobject_id) REFERENCES public.anyobject(id) DEFERRABLE;


--
-- Name: anyobject_anytypeclass anyobject_anytypeclass_anytypeclass_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject_anytypeclass
    ADD CONSTRAINT anyobject_anytypeclass_anytypeclass_id_fkey FOREIGN KEY (anytypeclass_id) REFERENCES public.anytypeclass(id) DEFERRABLE;


--
-- Name: anyobject_externalresource anyobject_externalresource_anyobject_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject_externalresource
    ADD CONSTRAINT anyobject_externalresource_anyobject_id_fkey FOREIGN KEY (anyobject_id) REFERENCES public.anyobject(id) DEFERRABLE;


--
-- Name: anyobject_externalresource anyobject_externalresource_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject_externalresource
    ADD CONSTRAINT anyobject_externalresource_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: anyobject anyobject_gmanager_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject
    ADD CONSTRAINT anyobject_gmanager_id_fkey FOREIGN KEY (gmanager_id) REFERENCES public.syncopegroup(id) DEFERRABLE;


--
-- Name: anyobject anyobject_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject
    ADD CONSTRAINT anyobject_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: anyobject anyobject_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject
    ADD CONSTRAINT anyobject_type_id_fkey FOREIGN KEY (type_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: anyobject anyobject_umanager_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anyobject
    ADD CONSTRAINT anyobject_umanager_id_fkey FOREIGN KEY (umanager_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: anytemplatelivesynctask anytemplatelivesynctask_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplatelivesynctask
    ADD CONSTRAINT anytemplatelivesynctask_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: anytemplatelivesynctask anytemplatelivesynctask_livesynctask_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplatelivesynctask
    ADD CONSTRAINT anytemplatelivesynctask_livesynctask_id_fkey FOREIGN KEY (livesynctask_id) REFERENCES public.livesynctask(id) DEFERRABLE;


--
-- Name: anytemplatepulltask anytemplatepulltask_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplatepulltask
    ADD CONSTRAINT anytemplatepulltask_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: anytemplatepulltask anytemplatepulltask_pulltask_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplatepulltask
    ADD CONSTRAINT anytemplatepulltask_pulltask_id_fkey FOREIGN KEY (pulltask_id) REFERENCES public.pulltask(id) DEFERRABLE;


--
-- Name: anytemplaterealm anytemplaterealm_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplaterealm
    ADD CONSTRAINT anytemplaterealm_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: anytemplaterealm anytemplaterealm_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytemplaterealm
    ADD CONSTRAINT anytemplaterealm_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: anytype_anytypeclass anytype_anytypeclass_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytype_anytypeclass
    ADD CONSTRAINT anytype_anytypeclass_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: anytype_anytypeclass anytype_anytypeclass_anytypeclass_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.anytype_anytypeclass
    ADD CONSTRAINT anytype_anytypeclass_anytypeclass_id_fkey FOREIGN KEY (anytypeclass_id) REFERENCES public.anytypeclass(id) DEFERRABLE;


--
-- Name: arelationship arelationship_left_anyobject_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.arelationship
    ADD CONSTRAINT arelationship_left_anyobject_id_fkey FOREIGN KEY (left_anyobject_id) REFERENCES public.anyobject(id) DEFERRABLE;


--
-- Name: arelationship arelationship_right_anyobject_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.arelationship
    ADD CONSTRAINT arelationship_right_anyobject_id_fkey FOREIGN KEY (right_anyobject_id) REFERENCES public.anyobject(id) DEFERRABLE;


--
-- Name: arelationship arelationship_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.arelationship
    ADD CONSTRAINT arelationship_type_id_fkey FOREIGN KEY (type_id) REFERENCES public.relationshiptype(id) DEFERRABLE;


--
-- Name: casspclientapp casspclientapp_accesspolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.casspclientapp
    ADD CONSTRAINT casspclientapp_accesspolicy_id_fkey FOREIGN KEY (accesspolicy_id) REFERENCES public.accesspolicy(id) DEFERRABLE;


--
-- Name: casspclientapp casspclientapp_attrreleasepolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.casspclientapp
    ADD CONSTRAINT casspclientapp_attrreleasepolicy_id_fkey FOREIGN KEY (attrreleasepolicy_id) REFERENCES public.attrreleasepolicy(id) DEFERRABLE;


--
-- Name: casspclientapp casspclientapp_authpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.casspclientapp
    ADD CONSTRAINT casspclientapp_authpolicy_id_fkey FOREIGN KEY (authpolicy_id) REFERENCES public.authpolicy(id) DEFERRABLE;


--
-- Name: casspclientapp casspclientapp_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.casspclientapp
    ADD CONSTRAINT casspclientapp_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: casspclientapp casspclientapp_ticketexpirationpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.casspclientapp
    ADD CONSTRAINT casspclientapp_ticketexpirationpolicy_id_fkey FOREIGN KEY (ticketexpirationpolicy_id) REFERENCES public.ticketexpirationpolicy(id) DEFERRABLE;


--
-- Name: conninstance conninstance_adminrealm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conninstance
    ADD CONSTRAINT conninstance_adminrealm_id_fkey FOREIGN KEY (adminrealm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: delegation delegation_delegated_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.delegation
    ADD CONSTRAINT delegation_delegated_id_fkey FOREIGN KEY (delegated_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: delegation delegation_delegating_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.delegation
    ADD CONSTRAINT delegation_delegating_id_fkey FOREIGN KEY (delegating_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: delegation_syncoperole delegation_syncoperole_jpadelegation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.delegation_syncoperole
    ADD CONSTRAINT delegation_syncoperole_jpadelegation_id_fkey FOREIGN KEY (jpadelegation_id) REFERENCES public.delegation(id) DEFERRABLE;


--
-- Name: delegation_syncoperole delegation_syncoperole_roles_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.delegation_syncoperole
    ADD CONSTRAINT delegation_syncoperole_roles_id_fkey FOREIGN KEY (roles_id) REFERENCES public.syncoperole(id) DEFERRABLE;


--
-- Name: derschema derschema_anytypeclass_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.derschema
    ADD CONSTRAINT derschema_anytypeclass_id_fkey FOREIGN KEY (anytypeclass_id) REFERENCES public.anytypeclass(id) DEFERRABLE;


--
-- Name: derschema derschema_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.derschema
    ADD CONSTRAINT derschema_id_fkey FOREIGN KEY (id) REFERENCES public.syncopeschema(id) DEFERRABLE;


--
-- Name: externalresource externalresource_accountpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresource
    ADD CONSTRAINT externalresource_accountpolicy_id_fkey FOREIGN KEY (accountpolicy_id) REFERENCES public.accountpolicy(id) DEFERRABLE;


--
-- Name: externalresource externalresource_connector_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresource
    ADD CONSTRAINT externalresource_connector_id_fkey FOREIGN KEY (connector_id) REFERENCES public.conninstance(id) DEFERRABLE;


--
-- Name: externalresource externalresource_inboundpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresource
    ADD CONSTRAINT externalresource_inboundpolicy_id_fkey FOREIGN KEY (inboundpolicy_id) REFERENCES public.inboundpolicy(id) DEFERRABLE;


--
-- Name: externalresource externalresource_passwordpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresource
    ADD CONSTRAINT externalresource_passwordpolicy_id_fkey FOREIGN KEY (passwordpolicy_id) REFERENCES public.passwordpolicy(id) DEFERRABLE;


--
-- Name: externalresource externalresource_propagationpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresource
    ADD CONSTRAINT externalresource_propagationpolicy_id_fkey FOREIGN KEY (propagationpolicy_id) REFERENCES public.propagationpolicy(id) DEFERRABLE;


--
-- Name: externalresource externalresource_provisionsorter_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresource
    ADD CONSTRAINT externalresource_provisionsorter_id_fkey FOREIGN KEY (provisionsorter_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: externalresource externalresource_pushpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresource
    ADD CONSTRAINT externalresource_pushpolicy_id_fkey FOREIGN KEY (pushpolicy_id) REFERENCES public.pushpolicy(id) DEFERRABLE;


--
-- Name: externalresourcepropaction externalresourcepropaction_implementation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresourcepropaction
    ADD CONSTRAINT externalresourcepropaction_implementation_id_fkey FOREIGN KEY (implementation_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: externalresourcepropaction externalresourcepropaction_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.externalresourcepropaction
    ADD CONSTRAINT externalresourcepropaction_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: fiqlquery fiqlquery_owner_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fiqlquery
    ADD CONSTRAINT fiqlquery_owner_id_fkey FOREIGN KEY (owner_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: formpropertydef formpropertydef_macrotask_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.formpropertydef
    ADD CONSTRAINT formpropertydef_macrotask_id_fkey FOREIGN KEY (macrotask_id) REFERENCES public.macrotask(id) DEFERRABLE;


--
-- Name: grelationship grelationship_anyobject_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grelationship
    ADD CONSTRAINT grelationship_anyobject_id_fkey FOREIGN KEY (anyobject_id) REFERENCES public.anyobject(id) DEFERRABLE;


--
-- Name: grelationship grelationship_group_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grelationship
    ADD CONSTRAINT grelationship_group_id_fkey FOREIGN KEY (group_id) REFERENCES public.syncopegroup(id) DEFERRABLE;


--
-- Name: grelationship grelationship_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grelationship
    ADD CONSTRAINT grelationship_type_id_fkey FOREIGN KEY (type_id) REFERENCES public.relationshiptype(id) DEFERRABLE;


--
-- Name: grouptypeextension grouptypeextension_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grouptypeextension
    ADD CONSTRAINT grouptypeextension_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: grouptypeextension_class grouptypeextension_class_anytypeclass_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grouptypeextension_class
    ADD CONSTRAINT grouptypeextension_class_anytypeclass_id_fkey FOREIGN KEY (anytypeclass_id) REFERENCES public.anytypeclass(id) DEFERRABLE;


--
-- Name: grouptypeextension_class grouptypeextension_class_typeextension_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grouptypeextension_class
    ADD CONSTRAINT grouptypeextension_class_typeextension_id_fkey FOREIGN KEY (typeextension_id) REFERENCES public.grouptypeextension(id) DEFERRABLE;


--
-- Name: grouptypeextension grouptypeextension_group_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grouptypeextension
    ADD CONSTRAINT grouptypeextension_group_id_fkey FOREIGN KEY (group_id) REFERENCES public.syncopegroup(id) DEFERRABLE;


--
-- Name: inboundcorrelationruleentity inboundcorrelationruleentity_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inboundcorrelationruleentity
    ADD CONSTRAINT inboundcorrelationruleentity_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: inboundcorrelationruleentity inboundcorrelationruleentity_implementation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inboundcorrelationruleentity
    ADD CONSTRAINT inboundcorrelationruleentity_implementation_id_fkey FOREIGN KEY (implementation_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: inboundcorrelationruleentity inboundcorrelationruleentity_inboundpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inboundcorrelationruleentity
    ADD CONSTRAINT inboundcorrelationruleentity_inboundpolicy_id_fkey FOREIGN KEY (inboundpolicy_id) REFERENCES public.inboundpolicy(id) DEFERRABLE;


--
-- Name: linkedaccount linkedaccount_owner_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.linkedaccount
    ADD CONSTRAINT linkedaccount_owner_id_fkey FOREIGN KEY (owner_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: linkedaccount linkedaccount_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.linkedaccount
    ADD CONSTRAINT linkedaccount_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: livesynctask livesynctask_destinationrealm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctask
    ADD CONSTRAINT livesynctask_destinationrealm_id_fkey FOREIGN KEY (destinationrealm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: livesynctask livesynctask_jobdelegate_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctask
    ADD CONSTRAINT livesynctask_jobdelegate_id_fkey FOREIGN KEY (jobdelegate_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: livesynctask livesynctask_livesyncdeltamapper_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctask
    ADD CONSTRAINT livesynctask_livesyncdeltamapper_id_fkey FOREIGN KEY (livesyncdeltamapper_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: livesynctask livesynctask_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctask
    ADD CONSTRAINT livesynctask_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: livesynctaskaction livesynctaskaction_implementation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctaskaction
    ADD CONSTRAINT livesynctaskaction_implementation_id_fkey FOREIGN KEY (implementation_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: livesynctaskaction livesynctaskaction_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctaskaction
    ADD CONSTRAINT livesynctaskaction_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.livesynctask(id) DEFERRABLE;


--
-- Name: livesynctaskexec livesynctaskexec_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.livesynctaskexec
    ADD CONSTRAINT livesynctaskexec_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.livesynctask(id) DEFERRABLE;


--
-- Name: macrotask macrotask_jobdelegate_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotask
    ADD CONSTRAINT macrotask_jobdelegate_id_fkey FOREIGN KEY (jobdelegate_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: macrotask macrotask_macroactions_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotask
    ADD CONSTRAINT macrotask_macroactions_id_fkey FOREIGN KEY (macroactions_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: macrotask macrotask_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotask
    ADD CONSTRAINT macrotask_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: macrotaskcommand macrotaskcommand_command_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotaskcommand
    ADD CONSTRAINT macrotaskcommand_command_id_fkey FOREIGN KEY (command_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: macrotaskcommand macrotaskcommand_macrotask_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotaskcommand
    ADD CONSTRAINT macrotaskcommand_macrotask_id_fkey FOREIGN KEY (macrotask_id) REFERENCES public.macrotask(id) DEFERRABLE;


--
-- Name: macrotaskexec macrotaskexec_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.macrotaskexec
    ADD CONSTRAINT macrotaskexec_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.macrotask(id) DEFERRABLE;


--
-- Name: notification notification_recipientsprovider_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notification
    ADD CONSTRAINT notification_recipientsprovider_id_fkey FOREIGN KEY (recipientsprovider_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: notification notification_template_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notification
    ADD CONSTRAINT notification_template_id_fkey FOREIGN KEY (template_id) REFERENCES public.mailtemplate(id) DEFERRABLE;


--
-- Name: notificationtask notificationtask_notification_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notificationtask
    ADD CONSTRAINT notificationtask_notification_id_fkey FOREIGN KEY (notification_id) REFERENCES public.notification(id) DEFERRABLE;


--
-- Name: notificationtaskexec notificationtaskexec_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notificationtaskexec
    ADD CONSTRAINT notificationtaskexec_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.notificationtask(id) DEFERRABLE;


--
-- Name: oidcrpclientapp oidcrpclientapp_accesspolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcrpclientapp
    ADD CONSTRAINT oidcrpclientapp_accesspolicy_id_fkey FOREIGN KEY (accesspolicy_id) REFERENCES public.accesspolicy(id) DEFERRABLE;


--
-- Name: oidcrpclientapp oidcrpclientapp_attrreleasepolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcrpclientapp
    ADD CONSTRAINT oidcrpclientapp_attrreleasepolicy_id_fkey FOREIGN KEY (attrreleasepolicy_id) REFERENCES public.attrreleasepolicy(id) DEFERRABLE;


--
-- Name: oidcrpclientapp oidcrpclientapp_authpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcrpclientapp
    ADD CONSTRAINT oidcrpclientapp_authpolicy_id_fkey FOREIGN KEY (authpolicy_id) REFERENCES public.authpolicy(id) DEFERRABLE;


--
-- Name: oidcrpclientapp oidcrpclientapp_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcrpclientapp
    ADD CONSTRAINT oidcrpclientapp_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: oidcrpclientapp oidcrpclientapp_ticketexpirationpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.oidcrpclientapp
    ADD CONSTRAINT oidcrpclientapp_ticketexpirationpolicy_id_fkey FOREIGN KEY (ticketexpirationpolicy_id) REFERENCES public.ticketexpirationpolicy(id) DEFERRABLE;


--
-- Name: passwordpolicyrule passwordpolicyrule_implementation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.passwordpolicyrule
    ADD CONSTRAINT passwordpolicyrule_implementation_id_fkey FOREIGN KEY (implementation_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: passwordpolicyrule passwordpolicyrule_policy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.passwordpolicyrule
    ADD CONSTRAINT passwordpolicyrule_policy_id_fkey FOREIGN KEY (policy_id) REFERENCES public.passwordpolicy(id) DEFERRABLE;


--
-- Name: plainschema plainschema_anytypeclass_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.plainschema
    ADD CONSTRAINT plainschema_anytypeclass_id_fkey FOREIGN KEY (anytypeclass_id) REFERENCES public.anytypeclass(id) DEFERRABLE;


--
-- Name: plainschema plainschema_dropdownvalueprovider_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.plainschema
    ADD CONSTRAINT plainschema_dropdownvalueprovider_id_fkey FOREIGN KEY (dropdownvalueprovider_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: plainschema plainschema_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.plainschema
    ADD CONSTRAINT plainschema_id_fkey FOREIGN KEY (id) REFERENCES public.syncopeschema(id) DEFERRABLE;


--
-- Name: plainschema plainschema_validator_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.plainschema
    ADD CONSTRAINT plainschema_validator_id_fkey FOREIGN KEY (validator_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: propagationtask propagationtask_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.propagationtask
    ADD CONSTRAINT propagationtask_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: propagationtaskexec propagationtaskexec_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.propagationtaskexec
    ADD CONSTRAINT propagationtaskexec_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.propagationtask(id) DEFERRABLE;


--
-- Name: pulltask pulltask_destinationrealm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltask
    ADD CONSTRAINT pulltask_destinationrealm_id_fkey FOREIGN KEY (destinationrealm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: pulltask pulltask_jobdelegate_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltask
    ADD CONSTRAINT pulltask_jobdelegate_id_fkey FOREIGN KEY (jobdelegate_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: pulltask pulltask_reconfilterbuilder_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltask
    ADD CONSTRAINT pulltask_reconfilterbuilder_id_fkey FOREIGN KEY (reconfilterbuilder_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: pulltask pulltask_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltask
    ADD CONSTRAINT pulltask_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: pulltaskaction pulltaskaction_implementation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltaskaction
    ADD CONSTRAINT pulltaskaction_implementation_id_fkey FOREIGN KEY (implementation_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: pulltaskaction pulltaskaction_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltaskaction
    ADD CONSTRAINT pulltaskaction_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.pulltask(id) DEFERRABLE;


--
-- Name: pulltaskexec pulltaskexec_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pulltaskexec
    ADD CONSTRAINT pulltaskexec_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.pulltask(id) DEFERRABLE;


--
-- Name: pushcorrelationruleentity pushcorrelationruleentity_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushcorrelationruleentity
    ADD CONSTRAINT pushcorrelationruleentity_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: pushcorrelationruleentity pushcorrelationruleentity_implementation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushcorrelationruleentity
    ADD CONSTRAINT pushcorrelationruleentity_implementation_id_fkey FOREIGN KEY (implementation_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: pushcorrelationruleentity pushcorrelationruleentity_pushpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushcorrelationruleentity
    ADD CONSTRAINT pushcorrelationruleentity_pushpolicy_id_fkey FOREIGN KEY (pushpolicy_id) REFERENCES public.pushpolicy(id) DEFERRABLE;


--
-- Name: pushtask pushtask_jobdelegate_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtask
    ADD CONSTRAINT pushtask_jobdelegate_id_fkey FOREIGN KEY (jobdelegate_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: pushtask pushtask_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtask
    ADD CONSTRAINT pushtask_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: pushtask pushtask_sourcerealm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtask
    ADD CONSTRAINT pushtask_sourcerealm_id_fkey FOREIGN KEY (sourcerealm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: pushtaskaction pushtaskaction_implementation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtaskaction
    ADD CONSTRAINT pushtaskaction_implementation_id_fkey FOREIGN KEY (implementation_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: pushtaskaction pushtaskaction_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtaskaction
    ADD CONSTRAINT pushtaskaction_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.pushtask(id) DEFERRABLE;


--
-- Name: pushtaskexec pushtaskexec_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pushtaskexec
    ADD CONSTRAINT pushtaskexec_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.pushtask(id) DEFERRABLE;


--
-- Name: realm realm_accesspolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT realm_accesspolicy_id_fkey FOREIGN KEY (accesspolicy_id) REFERENCES public.accesspolicy(id) DEFERRABLE;


--
-- Name: realm realm_accountpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT realm_accountpolicy_id_fkey FOREIGN KEY (accountpolicy_id) REFERENCES public.accountpolicy(id) DEFERRABLE;


--
-- Name: realm_anytypeclass realm_anytypeclass_anytypeclass_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm_anytypeclass
    ADD CONSTRAINT realm_anytypeclass_anytypeclass_id_fkey FOREIGN KEY (anytypeclass_id) REFERENCES public.anytypeclass(id) DEFERRABLE;


--
-- Name: realm_anytypeclass realm_anytypeclass_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm_anytypeclass
    ADD CONSTRAINT realm_anytypeclass_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: realm realm_attrreleasepolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT realm_attrreleasepolicy_id_fkey FOREIGN KEY (attrreleasepolicy_id) REFERENCES public.attrreleasepolicy(id) DEFERRABLE;


--
-- Name: realm realm_authpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT realm_authpolicy_id_fkey FOREIGN KEY (authpolicy_id) REFERENCES public.authpolicy(id) DEFERRABLE;


--
-- Name: realm_externalresource realm_externalresource_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm_externalresource
    ADD CONSTRAINT realm_externalresource_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: realm_externalresource realm_externalresource_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm_externalresource
    ADD CONSTRAINT realm_externalresource_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: realm realm_parent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT realm_parent_id_fkey FOREIGN KEY (parent_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: realm realm_passwordpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT realm_passwordpolicy_id_fkey FOREIGN KEY (passwordpolicy_id) REFERENCES public.passwordpolicy(id) DEFERRABLE;


--
-- Name: realm realm_ticketexpirationpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realm
    ADD CONSTRAINT realm_ticketexpirationpolicy_id_fkey FOREIGN KEY (ticketexpirationpolicy_id) REFERENCES public.ticketexpirationpolicy(id) DEFERRABLE;


--
-- Name: realmaction realmaction_implementation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realmaction
    ADD CONSTRAINT realmaction_implementation_id_fkey FOREIGN KEY (implementation_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: realmaction realmaction_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.realmaction
    ADD CONSTRAINT realmaction_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: relationshiptype relationshiptype_leftendanytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.relationshiptype
    ADD CONSTRAINT relationshiptype_leftendanytype_id_fkey FOREIGN KEY (leftendanytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: relationshiptype relationshiptype_rightendanytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.relationshiptype
    ADD CONSTRAINT relationshiptype_rightendanytype_id_fkey FOREIGN KEY (rightendanytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: relationshiptypeextension relationshiptypeextension_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.relationshiptypeextension
    ADD CONSTRAINT relationshiptypeextension_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: relationshiptypeextension relationshiptypeextension_relationshiptype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.relationshiptypeextension
    ADD CONSTRAINT relationshiptypeextension_relationshiptype_id_fkey FOREIGN KEY (relationshiptype_id) REFERENCES public.relationshiptype(id) DEFERRABLE;


--
-- Name: reltypeextension_class reltypeextension_class_anytypeclass_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reltypeextension_class
    ADD CONSTRAINT reltypeextension_class_anytypeclass_id_fkey FOREIGN KEY (anytypeclass_id) REFERENCES public.anytypeclass(id) DEFERRABLE;


--
-- Name: reltypeextension_class reltypeextension_class_typeextension_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reltypeextension_class
    ADD CONSTRAINT reltypeextension_class_typeextension_id_fkey FOREIGN KEY (typeextension_id) REFERENCES public.relationshiptypeextension(id) DEFERRABLE;


--
-- Name: remediation remediation_anytype_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.remediation
    ADD CONSTRAINT remediation_anytype_id_fkey FOREIGN KEY (anytype_id) REFERENCES public.anytype(id) DEFERRABLE;


--
-- Name: remediation remediation_pulltask_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.remediation
    ADD CONSTRAINT remediation_pulltask_id_fkey FOREIGN KEY (pulltask_id) REFERENCES public.pulltask(id) DEFERRABLE;


--
-- Name: report report_jobdelegate_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.report
    ADD CONSTRAINT report_jobdelegate_id_fkey FOREIGN KEY (jobdelegate_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: reportexec reportexec_report_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reportexec
    ADD CONSTRAINT reportexec_report_id_fkey FOREIGN KEY (report_id) REFERENCES public.report(id) DEFERRABLE;


--
-- Name: saml2spclientapp saml2spclientapp_accesspolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2spclientapp
    ADD CONSTRAINT saml2spclientapp_accesspolicy_id_fkey FOREIGN KEY (accesspolicy_id) REFERENCES public.accesspolicy(id) DEFERRABLE;


--
-- Name: saml2spclientapp saml2spclientapp_attrreleasepolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2spclientapp
    ADD CONSTRAINT saml2spclientapp_attrreleasepolicy_id_fkey FOREIGN KEY (attrreleasepolicy_id) REFERENCES public.attrreleasepolicy(id) DEFERRABLE;


--
-- Name: saml2spclientapp saml2spclientapp_authpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2spclientapp
    ADD CONSTRAINT saml2spclientapp_authpolicy_id_fkey FOREIGN KEY (authpolicy_id) REFERENCES public.authpolicy(id) DEFERRABLE;


--
-- Name: saml2spclientapp saml2spclientapp_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2spclientapp
    ADD CONSTRAINT saml2spclientapp_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: saml2spclientapp saml2spclientapp_ticketexpirationpolicy_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.saml2spclientapp
    ADD CONSTRAINT saml2spclientapp_ticketexpirationpolicy_id_fkey FOREIGN KEY (ticketexpirationpolicy_id) REFERENCES public.ticketexpirationpolicy(id) DEFERRABLE;


--
-- Name: schedtask schedtask_jobdelegate_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.schedtask
    ADD CONSTRAINT schedtask_jobdelegate_id_fkey FOREIGN KEY (jobdelegate_id) REFERENCES public.implementation(id) DEFERRABLE;


--
-- Name: schedtaskexec schedtaskexec_task_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.schedtaskexec
    ADD CONSTRAINT schedtaskexec_task_id_fkey FOREIGN KEY (task_id) REFERENCES public.schedtask(id) DEFERRABLE;


--
-- Name: syncopegroup_anytypeclass syncopegroup_anytypeclass_anytypeclass_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup_anytypeclass
    ADD CONSTRAINT syncopegroup_anytypeclass_anytypeclass_id_fkey FOREIGN KEY (anytypeclass_id) REFERENCES public.anytypeclass(id) DEFERRABLE;


--
-- Name: syncopegroup_anytypeclass syncopegroup_anytypeclass_group_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup_anytypeclass
    ADD CONSTRAINT syncopegroup_anytypeclass_group_id_fkey FOREIGN KEY (group_id) REFERENCES public.syncopegroup(id) DEFERRABLE;


--
-- Name: syncopegroup_externalresource syncopegroup_externalresource_group_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup_externalresource
    ADD CONSTRAINT syncopegroup_externalresource_group_id_fkey FOREIGN KEY (group_id) REFERENCES public.syncopegroup(id) DEFERRABLE;


--
-- Name: syncopegroup_externalresource syncopegroup_externalresource_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup_externalresource
    ADD CONSTRAINT syncopegroup_externalresource_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: syncopegroup syncopegroup_gmanager_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup
    ADD CONSTRAINT syncopegroup_gmanager_id_fkey FOREIGN KEY (gmanager_id) REFERENCES public.syncopegroup(id) DEFERRABLE;


--
-- Name: syncopegroup syncopegroup_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup
    ADD CONSTRAINT syncopegroup_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: syncopegroup syncopegroup_umanager_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopegroup
    ADD CONSTRAINT syncopegroup_umanager_id_fkey FOREIGN KEY (umanager_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: syncoperole_realm syncoperole_realm_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncoperole_realm
    ADD CONSTRAINT syncoperole_realm_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: syncoperole_realm syncoperole_realm_role_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncoperole_realm
    ADD CONSTRAINT syncoperole_realm_role_id_fkey FOREIGN KEY (role_id) REFERENCES public.syncoperole(id) DEFERRABLE;


--
-- Name: syncopeuser_anytypeclass syncopeuser_anytypeclass_anytypeclass_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser_anytypeclass
    ADD CONSTRAINT syncopeuser_anytypeclass_anytypeclass_id_fkey FOREIGN KEY (anytypeclass_id) REFERENCES public.anytypeclass(id) DEFERRABLE;


--
-- Name: syncopeuser_anytypeclass syncopeuser_anytypeclass_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser_anytypeclass
    ADD CONSTRAINT syncopeuser_anytypeclass_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: syncopeuser_externalresource syncopeuser_externalresource_resource_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser_externalresource
    ADD CONSTRAINT syncopeuser_externalresource_resource_id_fkey FOREIGN KEY (resource_id) REFERENCES public.externalresource(id) DEFERRABLE;


--
-- Name: syncopeuser_externalresource syncopeuser_externalresource_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser_externalresource
    ADD CONSTRAINT syncopeuser_externalresource_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: syncopeuser syncopeuser_gmanager_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser
    ADD CONSTRAINT syncopeuser_gmanager_id_fkey FOREIGN KEY (gmanager_id) REFERENCES public.syncopegroup(id) DEFERRABLE;


--
-- Name: syncopeuser syncopeuser_realm_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser
    ADD CONSTRAINT syncopeuser_realm_id_fkey FOREIGN KEY (realm_id) REFERENCES public.realm(id) DEFERRABLE;


--
-- Name: syncopeuser syncopeuser_securityquestion_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser
    ADD CONSTRAINT syncopeuser_securityquestion_id_fkey FOREIGN KEY (securityquestion_id) REFERENCES public.securityquestion(id) DEFERRABLE;


--
-- Name: syncopeuser_syncoperole syncopeuser_syncoperole_role_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser_syncoperole
    ADD CONSTRAINT syncopeuser_syncoperole_role_id_fkey FOREIGN KEY (role_id) REFERENCES public.syncoperole(id) DEFERRABLE;


--
-- Name: syncopeuser_syncoperole syncopeuser_syncoperole_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser_syncoperole
    ADD CONSTRAINT syncopeuser_syncoperole_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: syncopeuser syncopeuser_umanager_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.syncopeuser
    ADD CONSTRAINT syncopeuser_umanager_id_fkey FOREIGN KEY (umanager_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: umembership umembership_group_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.umembership
    ADD CONSTRAINT umembership_group_id_fkey FOREIGN KEY (group_id) REFERENCES public.syncopegroup(id) DEFERRABLE;


--
-- Name: umembership umembership_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.umembership
    ADD CONSTRAINT umembership_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- Name: urelationship urelationship_anyobject_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.urelationship
    ADD CONSTRAINT urelationship_anyobject_id_fkey FOREIGN KEY (anyobject_id) REFERENCES public.anyobject(id) DEFERRABLE;


--
-- Name: urelationship urelationship_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.urelationship
    ADD CONSTRAINT urelationship_type_id_fkey FOREIGN KEY (type_id) REFERENCES public.relationshiptype(id) DEFERRABLE;


--
-- Name: urelationship urelationship_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.urelationship
    ADD CONSTRAINT urelationship_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.syncopeuser(id) DEFERRABLE;


--
-- PostgreSQL database dump complete
--


