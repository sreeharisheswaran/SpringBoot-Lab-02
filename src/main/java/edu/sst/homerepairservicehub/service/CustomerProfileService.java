package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.exception.DuplicateEmailException;
import edu.sst.homerepairservicehub.exception.ResourceNotFoundException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.util.TagUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class CustomerProfileService {

    private final CustomerProfileRepository repository;

    public CustomerProfileService(CustomerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        assertEmailAvailable(email, null);

        CustomerProfile profile = new CustomerProfile();
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setAreaTags(TagUtils.normalizeAll(request.areaTags()));
        return toResponse(save(profile, email));
    }

    public List<CustomerProfileResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    public CustomerProfileResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile profile = getOrThrow(id);
        String email = normalizeEmail(request.email());
        assertEmailAvailable(email, id);

        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setAreaTags(TagUtils.normalizeAll(request.areaTags()));
        return toResponse(save(profile, email));
    }

    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile profile = getOrThrow(id);

        // null (omitted or explicit) means "leave unchanged"
        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            assertEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.description() != null) {
            profile.setDescription(request.description().trim());
        }
        if (request.areaTags() != null) {
            profile.setAreaTags(TagUtils.normalizeAll(request.areaTags()));
        }
        return toResponse(save(profile, profile.getEmail()));
    }

    public List<CustomerProfileResponse> searchByTag(String tag) {
        String normalized = TagUtils.requireTag(tag);
        return repository.findDistinctByTag(normalized).stream().map(this::toResponse).toList();
    }

    // ---- helpers ----

    private CustomerProfile getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile " + id + " not found"));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Throws 409 if another profile (not {@code currentId}) already uses the email. */
    private void assertEmailAvailable(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateEmailException(email);
                });
    }

    /** Flushes so a race on the unique constraint surfaces here as a 409, not at commit time. */
    private CustomerProfile save(CustomerProfile profile, String email) {
        try {
            return repository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateEmailException(email);
        }
    }

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                profile.getAreaTags().stream().sorted().toList());
    }
}
