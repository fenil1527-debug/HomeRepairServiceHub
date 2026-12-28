package edu.sst.homerepairservicehub.entity;

import jakarta.persistence.*;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "repair_requests")
public class RepairRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private CustomerProfile owner;

    @Column(nullable = false, length = 2000)
    private String description;

    @ElementCollection
    @CollectionTable(name = "request_tags", joinColumns = @JoinColumn(name = "request_id"))
    @Column(name = "tag", nullable = false)
    private Set<String> tags = new LinkedHashSet<>();

    protected RepairRequest() {}

    public RepairRequest(CustomerProfile owner, String title, String description, Set<String> tags) {
        update(title, owner, description, tags);
    }

    public void update(String title, CustomerProfile owner, String description, Set<String> tags) {
        this.title = title;
        this.owner = Objects.requireNonNull(owner);
        this.description = description;
        if (!this.tags.equals(tags)) {
            this.tags.clear();
            this.tags.addAll(tags);
        }
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public CustomerProfile getOwner() {
        return owner;
    }

    public String getDescription() {
        return description;
    }

    public Set<String> getTags() {
        return tags;
    }
}
