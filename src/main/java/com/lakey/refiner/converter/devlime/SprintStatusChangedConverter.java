package com.lakey.refiner.converter.devlime;

import com.lakey.model.RawEvent;
import com.lakey.model.Timeline;
import com.lakey.refiner.ConversionResult;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SprintStatusChangedConverter extends AbstractDevLimeConverter {

    public SprintStatusChangedConverter() {
        super("SprintStatusChanged");
    }

    @Override
    public ConversionResult convert(RawEvent e) {
        List<Timeline> timelines = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        String teamId = req(e.payload(), "teamId", errors);
        String sprintId = req(e.payload(), "sprintId", errors);
        String toStatus = req(e.payload(), "toStatus", errors);
        if (teamId != null && sprintId != null && toStatus != null) {
            timelines.add(timeline(
                    e,
                    "ScrumTeam",
                    teamId,
                    "Sprint",
                    "Sprint %s 상태가 %s로 변경되었습니다.".formatted(sprintId, toStatus),
                    "Sprint",
                    sprintId
            ));
        }

        return ConversionResult.converted(timelines, List.of(), errors);
    }
}
