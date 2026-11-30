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
package org.apache.syncope.core.persistence.jpa.dao.repo;

import java.util.List;
import org.apache.syncope.common.keymaster.client.api.model.NetworkService;
import org.apache.syncope.core.persistence.api.dao.keymaster.NetworkServiceDAO;
import org.apache.syncope.core.persistence.api.entity.keymaster.NetworkServiceEntity;
import org.apache.syncope.core.persistence.jpa.entity.keymaster.JPANetworkService;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;

public interface NetworkServiceRepo
        extends ListCrudRepository<JPANetworkService, String>, NetworkServiceDAO {

    @Query("SELECT e FROM JPANetworkService e WHERE e.type = :#{#serviceType}")
    @Override
    List<NetworkServiceEntity> findAll(NetworkService.Type serviceType);

    @Query("SELECT e FROM JPANetworkService e WHERE e.type = :#{#serviceType} AND e.domain = :#{#domain}")
    @Override
    List<NetworkServiceEntity> findAll(NetworkService.Type serviceType, String domain);

    @Modifying
    @Query("DELETE FROM JPANetworkService e WHERE e.type = :#{#service.type} AND e.address = :#{#service.address}")
    @Override
    void deleteAll(NetworkService service);
}
