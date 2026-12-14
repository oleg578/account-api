package org.devcorner.accountapi.login;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.devcorner.accountapi.account.Account;
import org.hibernate.annotations.Generated;

import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "login_history")
public class LoginHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(nullable = false)
    private String url;

    // Set by the DB (DEFAULT now()) and read back after insert.
    @Generated
    @Column(name = "logged_at", nullable = false)
    private Instant loggedAt;

    public LoginHistory(Account account, String url) {
        this.account = account;
        this.url = url;
    }
}
