package com.rommies.config;

import com.rommies.enums.AlertSeverity;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Component
@Validated
@ConfigurationProperties(prefix = "scam-alert.evaluation")
public class ScamAlertEvaluationProperties {

    @NotNull
    private Duration window = Duration.ofDays(7);

    @Min(1)
    private int uniqueReporterThreshold = 5;

    @Min(1)
    private int immediateScamReporterThreshold = 1;

    @NotNull
    private AlertSeverity immediateScamSeverity = AlertSeverity.HIGH;

    @Min(1)
    private int mediumSeverityReportCount = 3;

    @Min(1)
    private int highSeverityReportCount = 5;

    @Min(1)
    private int criticalSeverityReportCount = 10;

    public Duration getWindow() {
        return window;
    }

    public void setWindow(Duration window) {
        this.window = window;
    }

    public int getUniqueReporterThreshold() {
        return uniqueReporterThreshold;
    }

    public void setUniqueReporterThreshold(int uniqueReporterThreshold) {
        this.uniqueReporterThreshold = uniqueReporterThreshold;
    }

    public int getImmediateScamReporterThreshold() {
        return immediateScamReporterThreshold;
    }

    public void setImmediateScamReporterThreshold(int immediateScamReporterThreshold) {
        this.immediateScamReporterThreshold = immediateScamReporterThreshold;
    }

    public AlertSeverity getImmediateScamSeverity() {
        return immediateScamSeverity;
    }

    public void setImmediateScamSeverity(AlertSeverity immediateScamSeverity) {
        this.immediateScamSeverity = immediateScamSeverity;
    }

    public int getMediumSeverityReportCount() {
        return mediumSeverityReportCount;
    }

    public void setMediumSeverityReportCount(int mediumSeverityReportCount) {
        this.mediumSeverityReportCount = mediumSeverityReportCount;
    }

    public int getHighSeverityReportCount() {
        return highSeverityReportCount;
    }

    public void setHighSeverityReportCount(int highSeverityReportCount) {
        this.highSeverityReportCount = highSeverityReportCount;
    }

    public int getCriticalSeverityReportCount() {
        return criticalSeverityReportCount;
    }

    public void setCriticalSeverityReportCount(int criticalSeverityReportCount) {
        this.criticalSeverityReportCount = criticalSeverityReportCount;
    }
}
