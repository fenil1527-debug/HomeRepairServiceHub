package edu.sst.homerepairservicehub.entity;

import jakarta.persistence.*;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

@Entity
@Table(name = "customer_profiles")
public class CustomerProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, length = 2000)
    private String description;

    @ElementCollection
    @CollectionTable(name = "profile_tags", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "tag", nullable = false)
    private Set<String> tags = new LinkedHashSet<>();

    protected CustomerProfile() {}

    public CustomerProfile(String name, String email, String description, Set<String> tags) {
        update(name, email, description, tags);
    }

    public void update(String name, String email, String description, Set<String> tags) {
        this.name = name;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.description = description;
        if (!this.tags.equals(tags)) {
            this.tags.clear();
            this.tags.addAll(tags);
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getDescription() {
        return description;
    }

    public Set<String> getTags() {
        return tags;
    }
}
