package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.AllocationPolicyResponse;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.AllocationPolicyRepository;
import eiu.officehours.application.validation.AllocationPolicyValidator;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.error.*;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import tools.jackson.databind.ObjectMapper;

import java.util.*;

@RequiredArgsConstructor
public class AllocationPolicyService {
    private final AllocationPolicyRepository policies;
    private final CurrentUserService currentUsers;
    private final AllocationPolicyValidator validator;
    private final ObjectMapper mapper;
    private final DataAccess jdbc;

    @UnitOfWork(readOnly = true)
    public List<AllocationPolicyResponse> list() {
        List<AllocationPolicyResponse> result = new ArrayList<>();
        for (AllocationPolicy policy : policies.findAllByOrderByNameAsc())
            result.add(response(policy));
        return result;
    }

    @UnitOfWork
    public AllocationPolicyResponse create(
            AccessIdentity jwt, AllocationPolicyCreateRequest request) {
        lockAdmin(jwt);
        String config =
                mapper.writeValueAsString(
                        validator.normalize(request.getName(), request.getConfig()));
        if (policies.existsByName(request.getName()))
            throw new AppException(AllocationPolicyError.ALLOCATION_POLICY_EXISTS);
        return response(
                policies.saveAndFlush(
                        AllocationPolicy.builder().name(request.getName()).config(config).build()));
    }

    @UnitOfWork
    public AllocationPolicyResponse update(
            AccessIdentity jwt, UUID id, AllocationPolicyUpdateRequest request) {
        lockAdmin(jwt);
        AllocationPolicy policy = require(id);
        policy.setConfig(
                mapper.writeValueAsString(
                        validator.normalize(policy.getName(), request.getConfig())));
        policy.setVersion(Math.addExact(policy.getVersion(), 1));
        return response(policies.saveAndFlush(policy));
    }

    @UnitOfWork
    public AllocationPolicyResponse activate(AccessIdentity jwt, UUID id) {
        lockAdmin(jwt);
        AllocationPolicy target = require(id);
        if (!target.isActive()) {
            for (AllocationPolicy policy : policies.findAllByOrderByNameAsc())
                if (policy.isActive()) policy.setActive(false);
            policies.flush();
            target.setActive(true);
            policies.saveAndFlush(target);
        }
        return response(target);
    }

    private void lockAdmin(AccessIdentity jwt) {
        jdbc.execute("AllocationPolicyService.lockAdmin.1");
        User actor = currentUsers.lock(jwt);
        if (actor.getRole() != UserRole.ADMIN) throw new AppException(AuthError.ACCESS_DENIED);
        jdbc.execute("AllocationPolicyService.lockAdmin.2");
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public AllocationPolicy lockActive() {
        // CẦN GIỮ: shared lock sau users và trước catalog/slot; config không đổi giữa snapshot và
        // offer commit.
        jdbc.execute("AllocationPolicyService.lockActive.1");
        AllocationPolicy policy =
                policies.findByIsActiveTrue()
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                AllocationPolicyError.NO_ACTIVE_ALLOCATION_POLICY));
        validator.normalize(policy.getName(), mapper.readTree(policy.getConfig()));
        return policy;
    }

    private AllocationPolicy require(UUID id) {
        return policies.findById(id)
                .orElseThrow(
                        () -> new AppException(AllocationPolicyError.ALLOCATION_POLICY_NOT_FOUND));
    }

    private AllocationPolicyResponse response(AllocationPolicy policy) {
        return new AllocationPolicyResponse(
                policy.getId(),
                policy.getName(),
                mapper.readTree(policy.getConfig()),
                policy.isActive(),
                policy.getVersion());
    }
}
