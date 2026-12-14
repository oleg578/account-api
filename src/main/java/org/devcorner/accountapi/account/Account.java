package org.devcorner.accountapi.account;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@ToString
@NoArgsConstructor
@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NonNull
    @NotBlank
    @Column(nullable = false)
    private String name;

    @NonNull
    @NotBlank
    @Column(nullable = false)
    private String email;

    @NonNull
    @Column(nullable = false)
    private String role;

    // Identity-based equality and hashCode: two Account instances are considered equal if they have the same non-null id.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Account other)) return false;
        return id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Account.class.hashCode();
    }
}
