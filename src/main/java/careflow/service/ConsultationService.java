package careflow.service;

import careflow.storage.FileHandler;

import careflow.model.Consultation;
import careflow.model.VitalSigns;
import careflow.model.Prescription;
import careflow.model.PrescriptionItem;

import careflow.util.VisitNotifier;
import careflow.util.VisitFinishedEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ConsultationService {

    private Map<String, Consultation> consultations = new HashMap<>();

    private VisitNotifier notifier;

    public ConsultationService(VisitNotifier notifier) {
        this.notifier = notifier;

        // load saved consultations when the program starts
        ArrayList<Consultation> saved = FileHandler.<Consultation>load("consultations");
        for (Consultation c : saved) {
            consultations.put(c.getId(), c);
        }
    }

    // saves all consultations to the file
    private void saveAll() {
        FileHandler.save("consultations", new ArrayList<>(consultations.values()));
    }

    public Consultation startConsultation(String patientId, String doctorId) {

        String consultationId = FileHandler.nextId(
                "CON",
                new ArrayList<>(consultations.values())
        );

        Consultation consultation = new Consultation(
                consultationId,
                patientId,
                doctorId,
                notifier
        );

        consultations.put(consultationId, consultation);
        saveAll();

        return consultation;
    }

    public void recordVitalSigns(String consultationId, VitalSigns vitalSigns) {
        Consultation consultation = findConsultation(consultationId);
        consultation.setVitalSigns(vitalSigns);
        saveAll();
    }

    public void addDiagnosis(String consultationId, String diagnosis) {
        Consultation consultation = findConsultation(consultationId);
        consultation.setDiagnosis(diagnosis);
        saveAll();
    }

    public void addNotes(String consultationId, String notes) {
        Consultation consultation = findConsultation(consultationId);
        consultation.setNotes(notes);
        saveAll();
    }

    public void addSymptoms(String consultationId, String symptoms) {
        Consultation consultation = findConsultation(consultationId);
        consultation.setSymptoms(symptoms);
        saveAll();
    }

    public Prescription createPrescription(String consultationId) {

        Consultation consultation = findConsultation(consultationId);

        if (consultation.getPrescription() != null) {
            return consultation.getPrescription();
        }

        String prescriptionId = FileHandler.nextId(
                "PRE",
                getAllPrescriptions()
        );

        Prescription prescription = consultation.createPrescription(prescriptionId);
        saveAll();
        return prescription;
    }

    public void addPrescriptionItem(String consultationId, PrescriptionItem item) {

        Consultation consultation = findConsultation(consultationId);

        if (consultation.getPrescription() == null) {
            throw new IllegalStateException("Create a prescription first.");
        }

        consultation.getPrescription().addItem(item);
        saveAll();
    }

    private ArrayList<Prescription> getAllPrescriptions() {

        ArrayList<Prescription> all = new ArrayList<>();

        for (Consultation consultation : consultations.values()) {
            if (consultation.getPrescription() != null) {
                all.add(consultation.getPrescription());
            }
        }

        return all;
    }

    public void finishConsultation(String consultationId) {

        Consultation consultation = findConsultation(consultationId);

        if (consultation.isFinished()) {
            throw new IllegalStateException("Consultation is already finished.");
        }

        consultation.setFinished(true);
        saveAll();

        VisitFinishedEvent event = new VisitFinishedEvent(
                consultation.getConsultationId(),
                consultation.getPatientId(),
                consultation.getDoctorId()
        );

        notifier.notifyVisitFinished(event);
    }

    public Consultation getConsultation(String consultationId) {
        return findConsultation(consultationId);
    }

    private Consultation findConsultation(String consultationId) {

        Consultation consultation = consultations.get(consultationId);

        if (consultation == null) {
            throw new IllegalArgumentException("Consultation not found.");
        }

        return consultation;
    }
}