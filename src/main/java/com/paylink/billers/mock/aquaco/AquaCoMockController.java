package com.paylink.billers.mock.aquaco;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The fake AquaCo's web API: one SOAP-style endpoint that takes and returns
 * XML text, the way older company systems usually work.
 */
@RestController
@ConditionalOnProperty(name = "paylink.mock-billers.enabled", havingValue = "true", matchIfMissing = true)
@RequestMapping("/mock/aquaco")
public class AquaCoMockController {

    private final AquaCoSimulator aquaCo;

    public AquaCoMockController(AquaCoSimulator aquaCo) {
        this.aquaCo = aquaCo;
    }

    @PostMapping(value = "/soap", produces = MediaType.TEXT_XML_VALUE)
    public String soap(@RequestBody String xmlRequest) {
        return aquaCo.handle(xmlRequest);
    }
}
