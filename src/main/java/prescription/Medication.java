package prescription;



public class Medication {

    private String name;
    private String dosage;
    private String frequency;
    private String duration;

    public Medication(String name, String dosage,
                      String frequency, String duration) {

        this.name = name;
        this.dosage = dosage;
        this.frequency = frequency;
        this.duration = duration;
    }

    public void displayMedication() {

        System.out.println("Medicine: " + name);
        System.out.println("Dosage: " + dosage);
        System.out.println("Frequency: " + frequency);
        System.out.println("Duration: " + duration);
    }
}
