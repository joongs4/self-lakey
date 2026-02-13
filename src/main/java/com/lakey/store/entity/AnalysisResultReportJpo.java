package com.lakey.store.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "analysis_result_report")
public class AnalysisResultReportJpo extends AnalysisResultJpo {

    @Column(name = "title", length = 300)
    private String title;

    @Lob
    @Column(name = "body", nullable = false)
    private String body;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
}
