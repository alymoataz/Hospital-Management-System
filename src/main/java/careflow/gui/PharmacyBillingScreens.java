package careflow.gui;

import careflow.service.PharmacyBillingModule;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

// Person 4's part of the main window.
// MainController's createScreen(...) ends with
//     return PharmacyBillingScreens.orPlaceholder(name, new StackPane(label));
// For "Pharmacy" and "Billing" this returns Person 4's screens. For every other menu item it
// returns the "coming soon" placeholder unchanged, so the other screens are not affected.
public final class PharmacyBillingScreens {

    public static final String PHARMACY = "Pharmacy";
    public static final String BILLING = "Billing";

    private PharmacyBillingScreens() {
        // only static methods
    }

    public static Parent orPlaceholder(String menuItem, Parent placeholder) {
        if (!PHARMACY.equals(menuItem) && !BILLING.equals(menuItem)) {
            return placeholder;
        }
        try {
            if (PHARMACY.equals(menuItem)) {
                return new PharmacyScreen(PharmacyBillingModule.pharmacy(), PharmacyBillingModule::importFinishedVisits);
            }
            return new BillingScreen(PharmacyBillingModule.billing(), PharmacyBillingModule::importFinishedVisits);
        } catch (RuntimeException e) {
            // Scenario 2: a saved file can't be read. Show the reason instead of crashing.
            Label message = new Label(menuItem + " can't open. " + e.getMessage());
            message.getStyleClass().add("error-label");
            message.setWrapText(true);
            return new StackPane(message);
        }
    }
}