package com.example.features.massage.provider

import com.example.features.massage.models.MassageGenderCombination
import com.example.features.massage.models.MassageProviderProfile
import com.example.features.massage.models.MassageVerificationStatus

/**
 * Helpers for verified badge checks and filtering across all 4 lawful client-provider gender combinations.
 */
object MassageProviderDirectoryHelper {

    fun isVerifiedProvider(provider: MassageProviderProfile): Boolean =
        MassageVerificationStatus.fromCode(provider.verificationStatus) == MassageVerificationStatus.VERIFIED

    fun matchesGenderCombination(
        provider: MassageProviderProfile,
        combination: MassageGenderCombination
    ): Boolean {
        val providerGender = provider.providerGender.uppercase()
        val clients = provider.supportedClientGenders.map { it.uppercase() }
        return when (combination) {
            MassageGenderCombination.ALL -> true
            MassageGenderCombination.MALE_CLIENT_FEMALE_PROVIDER ->
                providerGender == "FEMALE" && "MALE" in clients
            MassageGenderCombination.FEMALE_CLIENT_FEMALE_PROVIDER ->
                providerGender == "FEMALE" && "FEMALE" in clients
            MassageGenderCombination.MALE_CLIENT_MALE_PROVIDER ->
                providerGender == "MALE" && "MALE" in clients
            MassageGenderCombination.FEMALE_CLIENT_MALE_PROVIDER ->
                providerGender == "MALE" && "FEMALE" in clients
        }
    }

    fun filterProviders(
        providers: List<MassageProviderProfile>,
        combination: MassageGenderCombination,
        categoryTitle: String?,
        districtFilter: String?
    ): List<MassageProviderProfile> = providers.filter { provider ->
        val comboOk = matchesGenderCombination(provider, combination)
        val catOk = categoryTitle.isNullOrBlank() ||
            provider.serviceCategories.any { it.equals(categoryTitle, ignoreCase = true) }
        val distOk = districtFilter.isNullOrBlank() ||
            provider.district.equals(districtFilter, ignoreCase = true)
        comboOk && catOk && distOk
    }
}
