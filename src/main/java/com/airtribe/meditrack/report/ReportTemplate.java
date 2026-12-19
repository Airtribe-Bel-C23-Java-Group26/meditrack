package com.airtribe.meditrack.report;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Template Method for consistent console reports.
 * The final render method fixes the report steps; subclasses provide the title
 * and report-specific body without changing the rendering sequence.
 */
public abstract class ReportTemplate {
    private static final DateTimeFormatter GENERATED_AT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public final String render() {
        String title = reportTitle();
        StringBuilder output = new StringBuilder();
        output.append(title).append(System.lineSeparator());
        output.append("=".repeat(title.length())).append(System.lineSeparator());
        appendBody(output);
        appendFooter(output);
        return output.toString();
    }

    protected abstract String reportTitle();
    protected abstract void appendBody(StringBuilder output);

    protected void appendFooter(StringBuilder output) {
        output.append("Generated: ")
                .append(LocalDateTime.now().format(GENERATED_AT))
                .append(System.lineSeparator());
    }
}
