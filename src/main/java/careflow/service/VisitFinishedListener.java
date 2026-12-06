package careflow.service;

// PLACEHOLDER for P3's Observer interface. P3's consultation code keeps a list of these
// listeners and calls onVisitFinished(...) on each one when the doctor finishes a visit.
// When you merge: delete this file and use P3's real interface in VisitInvoiceListener.
public interface VisitFinishedListener {

    void onVisitFinished(VisitFinishedEvent event);
}
