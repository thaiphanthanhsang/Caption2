package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

/** Phiên bản business của offer; không phải JPA @Version. Tab cũ không nhận offer mới. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WaitlistOfferRequest {
    @NotNull
    @Min(1)
    private Long offerVersion;
}
