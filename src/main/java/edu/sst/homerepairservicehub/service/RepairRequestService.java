package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.exception.ResourceNotFoundException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import edu.sst.homerepairservicehub.util.TagUtils;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class RepairRequestService {

    private final RepairRequestRepository repository;
    private final CustomerProfileRepository profileRepository;

    public RepairRequestService(RepairRequestRepository repository,
                                CustomerProfileRepository profileRepository) {
        this.repository = repository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        CustomerProfile owner = getOwnerOrThrow(request.ownerId());

        RepairRequest listing = new RepairRequest();
        listing.setTitle(request.title().trim());
        listing.setDescription(request.description().trim());
        listing.setCategoryTags(TagUtils.normalizeAll(request.categoryTags()));
        listing.setOwner(owner);
        return toResponse(repository.save(listing));
    }

    public List<RepairRequestResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    public RepairRequestResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest listing = getOrThrow(id);
        CustomerProfile owner = getOwnerOrThrow(request.ownerId());

        listing.setTitle(request.title().trim());
        listing.setDescription(request.description().trim());
        listing.setCategoryTags(TagUtils.normalizeAll(request.categoryTags()));
        listing.setOwner(owner);
        return toResponse(repository.save(listing));
    }

    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest listing = getOrThrow(id);

        // null (omitted or explicit) means "leave unchanged"
        if (request.title() != null) {
            listing.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            listing.setDescription(request.description().trim());
        }
        if (request.categoryTags() != null) {
            listing.setCategoryTags(TagUtils.normalizeAll(request.categoryTags()));
        }
        if (request.ownerId() != null) {
            listing.setOwner(getOwnerOrThrow(request.ownerId()));
        }
        return toResponse(repository.save(listing));
    }

    public List<RepairRequestResponse> searchByTag(String tag) {
        String normalized = TagUtils.requireTag(tag);
        return repository.findDistinctByTag(normalized).stream().map(this::toResponse).toList();
    }

    /** 404 if the owner does not exist; an existing owner with no listings gives an empty list. */
    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw new ResourceNotFoundException("Customer profile " + ownerId + " not found");
        }
        return repository.findByOwner_Id(ownerId).stream()
                .sorted(Comparator.comparing(RepairRequest::getId))
                .map(this::toResponse)
                .toList();
    }

    // ---- helpers ----

    private RepairRequest getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Repair request " + id + " not found"));
    }

    private CustomerProfile getOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile " + ownerId + " not found"));
    }

    private RepairRequestResponse toResponse(RepairRequest listing) {
        return new RepairRequestResponse(
                listing.getId(),
                listing.getTitle(),
                listing.getDescription(),
                listing.getCategoryTags().stream().sorted().toList(),
                listing.getOwner().getId());
    }
}
