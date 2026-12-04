package com.limelight.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.View;
import android.widget.GridView;

/**
 * GridView with TV-friendly UP navigation.
 *
 * <p>The stock GridView consumes DPAD_UP even on the first row, which traps the
 * focus in the PC grid. When UP is pressed on the first row, this view moves the
 * focus to the configured action-row target (usually "Add PC").</p>
 */
public class TvGridView extends GridView {

    private View upFocusTarget;

    public TvGridView(Context context) {
        super(context);
    }

    public TvGridView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public TvGridView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setUpFocusTarget(View target) {
        this.upFocusTarget = target;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP &&
                event.getAction() == KeyEvent.ACTION_DOWN &&
                isInFirstRow()) {
            View target = upFocusTarget;
            if (target == null) {
                target = focusSearch(View.FOCUS_UP);
            }
            if (target != null && target != this && target != getParent()) {
                final View focusTarget = target;
                // Post so the window has left touch mode before requesting focus.
                post(() -> {
                    if (!focusTarget.requestFocus()) {
                        focusTarget.requestFocusFromTouch();
                    }
                });
                return true;
            }
        }

        return super.onKeyDown(keyCode, event);
    }

    private boolean isInFirstRow() {
        int position = getSelectedItemPosition();
        if (position == INVALID_POSITION) {
            // In touch mode there may be no selection yet. Treat the first
            // visible row as the reference only while the grid is at the top;
            // otherwise let GridView handle UP normally.
            position = getFirstVisiblePosition();
        }

        int columns = getNumColumns();
        if (columns <= 0) {
            int available = getWidth() - getPaddingLeft() - getPaddingRight();
            int columnWidth = getColumnWidth();
            int spacing = getHorizontalSpacing();
            columns = columnWidth > 0
                    ? Math.max(1, (available + spacing) / (columnWidth + spacing))
                    : 1;
        }

        // Compare against the first row of the adapter, not the first row
        // currently visible. Using getFirstVisiblePosition() here made UP
        // escape to the action row from any scrolled position instead of
        // moving to the previous row.
        return position < columns;
    }
}
