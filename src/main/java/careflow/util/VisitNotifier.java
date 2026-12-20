package careflow.util;

import java.util.ArrayList;
import java.util.List;

public class VisitNotifier {

    private List<VisitFinishedListener> listeners =
            new ArrayList<>();

    public void addListener(VisitFinishedListener listener) {
        listeners.add(listener);
    }

    public void removeListener(VisitFinishedListener listener) {
        listeners.remove(listener);
    }

    public void notifyVisitFinished(VisitFinishedEvent event) {

        for (VisitFinishedListener listener :
                new ArrayList<>(listeners)) {

            listener.onVisitFinished(event);
        }
    }
}