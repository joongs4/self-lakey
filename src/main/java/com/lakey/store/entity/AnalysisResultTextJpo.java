package com.lakey.store.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "analysis_result_text")
public class AnalysisResultTextJpo extends AnalysisResultJpo {

    @Lob
    @Column(name = "text_value", nullable = false)
    private String textValue;

    public String getTextValue() { return textValue; }
    public void setTextValue(String textValue) { this.textValue = textValue; }
}
