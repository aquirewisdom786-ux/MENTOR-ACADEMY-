package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.model.AcademyCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class PublicTab(val label: String) {
    HOME("Home"),
    COURSES("Courses"),
    METHOD("Method"),
    ADMIT("Admission"),
    MORE("About")
}

data class AdmissionFormDraft(
    val studentFullName: String = "",
    val fatherName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "Male",
    val contactNumber: String = "",
    val guardianContact: String = "",
    val educationLevel: String = "",
    val selectedCourseId: String = AcademyCatalog.CORE_COURSES.first().id,
    val selectedCourseTitle: String = AcademyCatalog.CORE_COURSES.first().title,
    val previousEducation: String = "",
    val address: String = ""
)

data class ContactFormDraft(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val subject: String = "",
    val message: String = ""
)

class PublicPortalViewModel : ViewModel() {
    private val _selectedTab = MutableStateFlow(PublicTab.HOME)
    val selectedTab: StateFlow<PublicTab> = _selectedTab.asStateFlow()

    private val _selectedCourseId = MutableStateFlow<String?>(null)
    val selectedCourseId: StateFlow<String?> = _selectedCourseId.asStateFlow()

    private val _showContactPage = MutableStateFlow(false)
    val showContactPage: StateFlow<Boolean> = _showContactPage.asStateFlow()

    private val _showPortal = MutableStateFlow(false)
    val showPortal: StateFlow<Boolean> = _showPortal.asStateFlow()

    private val _admissionDraft = MutableStateFlow(AdmissionFormDraft())
    val admissionDraft: StateFlow<AdmissionFormDraft> = _admissionDraft.asStateFlow()

    private val _lastAdmissionRef = MutableStateFlow<String?>(null)
    val lastAdmissionRef: StateFlow<String?> = _lastAdmissionRef.asStateFlow()

    private val _contactDraft = MutableStateFlow(ContactFormDraft())
    val contactDraft: StateFlow<ContactFormDraft> = _contactDraft.asStateFlow()

    fun selectTab(tab: PublicTab) {
        _selectedTab.value = tab
        _selectedCourseId.value = null
        _showContactPage.value = false
        _showPortal.value = false
    }

    fun openCourse(courseId: String) {
        _selectedCourseId.value = courseId
        _showPortal.value = false
    }

    fun closeCourse() {
        _selectedCourseId.value = null
    }

    fun openAdmissionForCourse(courseId: String, courseTitle: String) {
        _admissionDraft.update {
            it.copy(selectedCourseId = courseId, selectedCourseTitle = courseTitle)
        }
        _selectedCourseId.value = null
        _selectedTab.value = PublicTab.ADMIT
        _showPortal.value = false
        _lastAdmissionRef.value = null
    }

    fun openContact() {
        _showContactPage.value = true
        _selectedTab.value = PublicTab.MORE
        _showPortal.value = false
    }

    fun closeContact() {
        _showContactPage.value = false
    }

    fun openPortal() {
        _showPortal.value = true
    }

    fun closePortal() {
        _showPortal.value = false
    }

    fun updateAdmissionDraft(transform: (AdmissionFormDraft) -> AdmissionFormDraft) {
        _admissionDraft.update(transform)
    }

    fun setAdmissionSubmittedRef(ref: String?) {
        _lastAdmissionRef.value = ref
        if (ref != null) {
            _admissionDraft.value = AdmissionFormDraft()
        }
    }

    fun updateContactDraft(transform: (ContactFormDraft) -> ContactFormDraft) {
        _contactDraft.update(transform)
    }

    fun clearContactDraft() {
        _contactDraft.value = ContactFormDraft()
    }
}
