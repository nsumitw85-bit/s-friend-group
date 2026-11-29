package com.example.features.massage.services

import com.example.features.massage.models.MassageGenderCombination
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.models.MassageVerificationStatus
import java.util.Locale

data class MassageSearchFilter(
    val query: String = "",
    val selectedCity: String = "",
    val selectedDistrict: String = "",
    val selectedCategoryId: String = "",
    val selectedCategoryName: String = "",
    val genderCombination: MassageGenderCombination = MassageGenderCombination.ALL,
    val maxPriceInr: Int? = null,
    val onlyVerifiedProviders: Boolean = true
)

/**
 * Pure Kotlin search and filtering engine for Massage Services and Verified Providers.
 * Automatically excludes blocked providers/users and unverified/suspended accounts.
 */
object MassageSearchRepository {

    fun filterProviders(
        providers: List<MassageProviderModel>,
        filter: MassageSearchFilter,
        blockedUids: Set<String> = emptySet()
    ): List<MassageProviderModel> {
        val q = filter.query.trim().lowercase(Locale.US)
        return providers.filter { p ->
            if (p.userId in blockedUids || p.providerId in blockedUids) return@filter false
            val isVerified = MassageVerificationStatus.fromCode(p.verificationStatus) == MassageVerificationStatus.VERIFIED ||
                p.verificationStatus.equals("APPROVED", ignoreCase = true)
            if (filter.onlyVerifiedProviders && (!isVerified || !p.accountActive)) return@filter false

            val cityMatch = filter.selectedCity.isBlank() ||
                p.city.equals(filter.selectedCity, ignoreCase = true)
            val districtMatch = filter.selectedDistrict.isBlank() ||
                p.district.equals(filter.selectedDistrict, ignoreCase = true)
            val catMatch = filter.selectedCategoryName.isBlank() ||
                p.serviceCategories.any { it.equals(filter.selectedCategoryName, ignoreCase = true) }
            val priceMatch = filter.maxPriceInr == null || p.startingFeeInr <= filter.maxPriceInr
            val genderMatch = matchesGenderCombo(p.providerGender, p.supportedClientGenders, filter.genderCombination)
            val queryMatch = q.isBlank() ||
                p.displayName.lowercase(Locale.US).contains(q) ||
                p.city.lowercase(Locale.US).contains(q) ||
                p.district.lowercase(Locale.US).contains(q) ||
                p.serviceArea.lowercase(Locale.US).contains(q) ||
                p.serviceCategories.any { it.lowercase(Locale.US).contains(q) }

            cityMatch && districtMatch && catMatch && priceMatch && genderMatch && queryMatch
        }
    }

    fun filterServices(
        services: List<MassageServiceModel>,
        providersById: Map<String, MassageProviderModel>,
        filter: MassageSearchFilter,
        blockedUids: Set<String> = emptySet()
    ): List<MassageServiceModel> {
        val q = filter.query.trim().lowercase(Locale.US)
        return services.filter { s ->
            if (!s.active || !s.moderatedStatus.equals("APPROVED", ignoreCase = true)) return@filter false
            if (s.providerUserId in blockedUids || s.providerId in blockedUids) return@filter false

            val provider = providersById[s.providerId]
            if (filter.onlyVerifiedProviders) {
                if (provider == null) return@filter false
                val provVerified = MassageVerificationStatus.fromCode(provider.verificationStatus) == MassageVerificationStatus.VERIFIED ||
                    provider.verificationStatus.equals("APPROVED", ignoreCase = true)
                if (!provVerified || !provider.accountActive) return@filter false
            }

            val cityMatch = filter.selectedCity.isBlank() ||
                s.city.equals(filter.selectedCity, ignoreCase = true) ||
                (provider?.city?.equals(filter.selectedCity, ignoreCase = true) == true)
            val districtMatch = filter.selectedDistrict.isBlank() ||
                s.district.equals(filter.selectedDistrict, ignoreCase = true) ||
                (provider?.district?.equals(filter.selectedDistrict, ignoreCase = true) == true)
            val catIdMatch = filter.selectedCategoryId.isBlank() ||
                s.categoryId.equals(filter.selectedCategoryId, ignoreCase = true)
            val catNameMatch = filter.selectedCategoryName.isBlank() ||
                s.categoryName.equals(filter.selectedCategoryName, ignoreCase = true)
            val priceMatch = filter.maxPriceInr == null || s.priceInr <= filter.maxPriceInr
            val genderMatch = if (provider != null) {
                matchesGenderCombo(provider.providerGender, provider.supportedClientGenders, filter.genderCombination)
            } else {
                filter.genderCombination == MassageGenderCombination.ALL
            }
            val queryMatch = q.isBlank() ||
                s.title.lowercase(Locale.US).contains(q) ||
                s.categoryName.lowercase(Locale.US).contains(q) ||
                s.providerName.lowercase(Locale.US).contains(q) ||
                s.city.lowercase(Locale.US).contains(q) ||
                s.district.lowercase(Locale.US).contains(q) ||
                s.serviceArea.lowercase(Locale.US).contains(q) ||
                s.description.lowercase(Locale.US).contains(q)

            cityMatch && districtMatch && catIdMatch && catNameMatch && priceMatch && genderMatch && queryMatch
        }
    }

    private fun matchesGenderCombo(
        providerGenderRaw: String,
        supportedClientsRaw: List<String>,
        combination: MassageGenderCombination
    ): Boolean {
        val pg = providerGenderRaw.uppercase(Locale.US)
        val clients = supportedClientsRaw.map { it.uppercase(Locale.US) }
        return when (combination) {
            MassageGenderCombination.ALL -> true
            MassageGenderCombination.MALE_CLIENT_FEMALE_PROVIDER -> pg == "FEMALE" && "MALE" in clients
            MassageGenderCombination.FEMALE_CLIENT_FEMALE_PROVIDER -> pg == "FEMALE" && "FEMALE" in clients
            MassageGenderCombination.MALE_CLIENT_MALE_PROVIDER -> pg == "MALE" && "MALE" in clients
            MassageGenderCombination.FEMALE_CLIENT_MALE_PROVIDER -> pg == "MALE" && "FEMALE" in clients
        }
    }
}
