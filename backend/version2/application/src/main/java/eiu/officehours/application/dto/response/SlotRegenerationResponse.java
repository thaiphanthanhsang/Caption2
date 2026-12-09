package eiu.officehours.application.dto.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlotRegenerationResponse {
    private int createdCount;
    private int updatedCount;
    private int deletedCount;
    private int withdrawnCount;
    private int retainedCount;
}
