package careflow.model;

    public class VitalSigns implements java.io.Serializable {

        private double temperature;
        private int heartRate;
        private int bloodPressure;
        private double weight;

        public VitalSigns(double temperature, int heartRate,
                          int bloodPressure, double weight) {

            this.temperature = temperature;
            this.heartRate = heartRate;
            this.bloodPressure = bloodPressure;
            this.weight = weight;
        }

        public double getTemperature() {
            return temperature;
        }

        public double getWeight() {
            return weight;
        }

        public int getBloodPressure() {
            return bloodPressure;
        }

        public int getHeartRate() {
            return heartRate;
        }



        public void displayVitals() {

            System.out.println("Temperature: " + temperature + " C");
            System.out.println("Heart Rate: " + heartRate + " bpm");
            System.out.println("Blood Pressure: " + bloodPressure);
            System.out.println("Weight: " + weight + " kg");
        }
    }

