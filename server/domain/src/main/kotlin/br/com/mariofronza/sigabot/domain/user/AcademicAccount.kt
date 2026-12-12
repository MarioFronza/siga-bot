package br.com.mariofronza.sigabot.domain.user

import br.com.mariofronza.sigabot.domain.ValueObject
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode

class AcademicAccount(
    val institution: InstitutionCode,
    val loginCiphertext: String,
    val loginDigest: ByteArray,
    val passwordCiphertext: String,
) : ValueObject
