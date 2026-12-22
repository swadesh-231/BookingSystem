package com.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Embeddable
@NoArgsConstructor
public class HotelContactInfo {

    @Column(name = "contact_address", length = 500)
    private String address;

    @Column(name = "contact_phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "contact_email", length = 255)
    private String email;

    @Column(name = "contact_location", length = 255)
    private String location;
}