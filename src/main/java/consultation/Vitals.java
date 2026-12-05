package consultation;

    public class Vitals {

        private double temperature;
        private int heartRate;
        private int bloodPressure;
        private double weight;

        public Vitals(double temperature, int heartRate,
                      int bloodPressure, double weight) {

            this.temperature = temperature;
            this.heartRate = heartRate;
            this.bloodPressure = bloodPressure;
            this.weight = weight;
        }

        public void displayVitals() {

            System.out.println("Temperature: " + temperature + " C");
            System.out.println("Heart Rate: " + heartRate + " bpm");
            System.out.println("Blood Pressure: " + bloodPressure);
            System.out.println("Weight: " + weight + " kg");
        }
    }
}
