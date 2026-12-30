package com.procureflow.workflow.impl;

import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.ApprovalStatus;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

/** Used by the OSGi version and the unit tests. */
public class InMemoryApprovalRequestRepository implements ApprovalRequestRepository {

    private final Map<Long, ApprovalRequest> requests = new ConcurrentSkipListMap<>();
    private final AtomicLong idSequence = new AtomicLong();

    @Override
    public ApprovalRequest save(ApprovalRequest request) {
        if (request.getId() == null) {
            request.setId(idSequence.incrementAndGet());
        }
        requests.put(request.getId(), request);
        return request;
    }

    @Override
    public Optional<ApprovalRequest> findById(Long id) {
        return Optional.ofNullable(requests.get(id));
    }

    @Override
    public List<ApprovalRequest> findPending() {
        return requests.values().stream()
                .filter(request -> request.getStatus() == ApprovalStatus.PENDING)
                .toList();
    }

    @Override
    public List<ApprovalRequest> findByReference(String requestType, Long referenceId) {
        return requests.values().stream()
                .filter(request -> request.getRequestType().equals(requestType)
                        && request.getReferenceId().equals(referenceId))
                .toList();
    }
}
