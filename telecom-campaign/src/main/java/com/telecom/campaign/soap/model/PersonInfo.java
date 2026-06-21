package com.telecom.campaign.soap.model;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Maps the Person object returned by the SOAP.Demo.cls FindPerson operation.
 *
 * The SOAP response structure:
 *   <Person>
 *     <Name>Smith, John A</Name>
 *     <SSN>555-12-3456</SSN>
 *     <DOB>1960-04-07</DOB>
 *     <Home>
 *       <Street>154 Cedar Street</Street>
 *       <City>Springfield</City>
 *       <State>NY</State>
 *       <Zip>10014</Zip>
 *     </Home>
 *   </Person>
 */
@Data
@NoArgsConstructor
public class PersonInfo {

    /** Numeric string ID assigned by the SOAP service (e.g. "1", "42") */
    private String id;
    private String name;
    private String ssn;
    private String dob;
    private String homeStreet;
    private String homeCity;
    private String homeState;
    private String homeZip;
    private String officeCity;
    private String officeState;
    private Long age;

    /**
     * Returns the SSN as the unique customer identifier.
     * Used to link rewards to purchase records.
     */
    public String getCustomerId() {
        return ssn;
    }
}
