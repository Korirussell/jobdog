package dev.jobdog.backend.job;

import dev.jobdog.backend.common.persistence.JsonMapConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.Map;

@Embeddable
public class PostingFacts {

    @Column(name = "no_sponsorship", insertable = false, updatable = false)
    private Boolean noSponsorship;

    @Column(name = "citizenship_required", insertable = false, updatable = false)
    private Boolean citizenshipRequired;

    @Column(name = "clearance_required", insertable = false, updatable = false)
    private Boolean clearanceRequired;

    @Column(name = "advanced_degree", insertable = false, updatable = false)
    private Boolean advancedDegree;

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "eligibility_evidence", columnDefinition = "jsonb", insertable = false, updatable = false)
    private Map<String, Object> eligibilityEvidence;

    @Column(name = "pay_min", insertable = false, updatable = false)
    private BigDecimal payMin;

    @Column(name = "pay_max", insertable = false, updatable = false)
    private BigDecimal payMax;

    @Column(name = "pay_currency", length = 3, insertable = false, updatable = false)
    private String payCurrency;

    @Column(name = "pay_period", length = 8, insertable = false, updatable = false)
    private String payPeriod;

    @Column(name = "pay_annual_min", insertable = false, updatable = false)
    private BigDecimal payAnnualMin;

    public Eligibility eligibility() {
        return new Eligibility(
                Boolean.TRUE.equals(noSponsorship),
                Boolean.TRUE.equals(citizenshipRequired),
                Boolean.TRUE.equals(clearanceRequired),
                Boolean.TRUE.equals(advancedDegree),
                eligibilityEvidence == null ? Map.of() : eligibilityEvidence);
    }

    public Pay pay() {
        return payMin == null ? null : new Pay(payMin, payMax, payCurrency, payPeriod);
    }

    public record Eligibility(
            boolean noSponsorship,
            boolean citizenshipRequired,
            boolean clearanceRequired,
            boolean advancedDegree,
            Map<String, Object> evidence
    ) {
    }

    public record Pay(BigDecimal min, BigDecimal max, String currency, String period) {
    }
}
