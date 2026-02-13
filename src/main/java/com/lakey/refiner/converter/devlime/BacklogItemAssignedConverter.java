package com.lakey.refiner.converter.devlime;

import com.lakey.model.RawEvent;
import com.lakey.model.Timeline;
import com.lakey.refiner.ConversionResult;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BacklogItemAssignedConverter extends AbstractDevLimeConverter {

    public BacklogItemAssignedConverter() {
        super("BacklogItemAssigned");
    }

    @Override
    public ConversionResult convert(RawEvent e) {
        List<Timeline> timelines = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        String teamId = req(e.payload(), "teamId", errors);
        String sprintId = req(e.payload(), "sprintId", errors);
        String backlogItemId = req(e.payload(), "backlogItemId", errors);
        if (teamId != null && sprintId != null && backlogItemId != null) {
            timelines.add(timeline(
                    e,
                    "ScrumTeam",
                    teamId,
                    "Work",
                    "Backlog %s가 Sprint %s에 배정되었습니다.".formatted(backlogItemId, sprintId),
                    "BacklogItem",
                    backlogItemId
            ));
        }

        return ConversionResult.converted(timelines, List.of(), errors);
    }
}
