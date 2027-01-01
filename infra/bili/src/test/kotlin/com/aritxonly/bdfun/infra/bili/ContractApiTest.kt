package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.model.user.ContractSignResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContractApiTest {
    @Test fun successCodeIsFreshSign() {
        assertEquals(ContractSignResult.Signed, contractSignResultForCode(0))
    }

    @Test fun alreadySignedCodeIsNotFreshSign() {
        assertEquals(ContractSignResult.AlreadySigned, contractSignResultForCode(158001))
    }

    @Test fun otherCodesAreBusinessErrors() {
        assertNull(contractSignResultForCode(10004))
        assertNull(contractSignResultForCode(158002))
    }
}
