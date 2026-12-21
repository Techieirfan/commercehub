package com.commercehub.profile;
import com.commercehub.auth.Account;
import com.commercehub.common.BaseEntity;
import jakarta.persistence.*;

@Entity @Table(name="addresses",indexes=@Index(name="ix_address_customer_city",columnList="account_id,city"))
class Address extends BaseEntity{
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="account_id") private Account account;
    @Column(nullable=false,length=200) private String street;
    @Column(nullable=false,length=80) private String city;
    @Column(nullable=false,length=80) private String state;
    @Column(nullable=false,length=12) private String postalCode;
    protected Address(){}
    Address(Account account,String street,String city,String state,String postalCode){
        this.account=account;this.street=street;this.city=city;this.state=state;this.postalCode=postalCode;
    }
    public String getStreet(){return street;}public String getCity(){return city;}public String getState(){return state;}public String getPostalCode(){return postalCode;}
}
