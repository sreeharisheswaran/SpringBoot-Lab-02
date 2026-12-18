package edu.sst.homerepairservicehub.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "customer_profile")
public class CustomerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Stored trimmed and lower-cased; unique. */
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 500)
    private String description;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "customer_profile_area_tags",
            joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "tag", nullable = false, length = 50)
    private Set<String> areaTags = new LinkedHashSet<>();

    /** Inverse side of RepairRequest.owner: one profile can own many listings. */
    @OneToMany(mappedBy = "owner")
    private List<RepairRequest> listings = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getAreaTags() {
        return areaTags;
    }

    public void setAreaTags(Collection<String> tags) {
        Set<String> copy = new LinkedHashSet<>(tags);
        this.areaTags.clear();
        this.areaTags.addAll(copy);
    }

    public List<RepairRequest> getListings() {
        return listings;
    }
}
