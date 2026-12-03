package com.unibudget.view;

/**
 * Contract for dashboard view panels that refresh their displayed data for a selected month.
 */
public interface RefreshableView {

    void refreshData(String monthYear);
}
