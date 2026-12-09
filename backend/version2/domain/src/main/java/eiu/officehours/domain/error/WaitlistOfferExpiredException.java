package eiu.officehours.domain.error;

import eiu.officehours.domain.error.categories.WaitlistEntryError;

/** CẦN GIỮ: expiry/audit/outbox phải COMMIT dù API trả409 cho người nhận trễ. */
public class WaitlistOfferExpiredException extends AppException {
    public WaitlistOfferExpiredException() {
        super(WaitlistEntryError.OFFER_EXPIRED);
    }
}
