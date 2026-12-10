package ir.gatewayhub.payment.api.spi;

import java.net.URI;

public record TokenResult(String providerRef, URI redirectUrl) {

}
