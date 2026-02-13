package com.lakey.refiner.converter.devlime;

import com.lakey.model.RawEvent;
import com.lakey.model.Timeline;
import com.lakey.refiner.ConversionResult;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SprintCreatedConverter extends AbstractDevLimeConverter {

    public SprintCreatedConverter() {
        super("SprintCreated");
    }

    @Override
    public ConversionResult convert(RawEvent e) {
        List<Timeline> timelines = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        String teamId = req(e.payload(), "teamId", errors);
        String sprintId = req(e.payload(), "sprintId", errors);
        String goal = opt(e.payload(), "goal");
        if (teamId != null && sprintId != null) {
            timelines.add(timeline(
                    e,
                    "ScrumTeam",
                    teamId,
                    "Sprint",
                    "Sprint %s가 등록되었습니다. 목표: %s".formatted(sprintId, nullToDash(goal)),
                    "Sprint",
                    sprintId
            ));
        }

        return ConversionResult.converted(timelines, List.of(), errors);
    }
}
