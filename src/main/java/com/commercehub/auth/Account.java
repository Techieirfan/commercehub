package com.commercehub.auth;

import com.commercehub.common.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name="accounts",uniqueConstraints=@UniqueConstraint(name="uq_account_email",columnNames="email"))
public class Account extends BaseEntity {
    public enum Role { CUSTOMER, ADMIN }
    @Column(nullable=false,length=160) private String email;
    @Column(nullable=false,length=120) private String name;
    @Column(nullable=false) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private Role role;
    protected Account() {}
    public Account(String email,String name,String passwordHash,Role role) {
        this.email=email; this.name=name; this.passwordHash=passwordHash; this.role=role;
    }
    public String getEmail(){return email;}
    public String getName(){return name;}
    void rename(String name) {
        this.name = name;
    }
    public String getPasswordHash(){return passwordHash;}
    public Role getRole(){return role;}
}
