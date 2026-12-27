package com.example.livestreamapp

import android.view.View
import android.widget.AdapterView

class LeagueSelectionListener(
    private val isUpdating: () -> Boolean,
    private val onSelected: (Int) -> Unit
) : AdapterView.OnItemSelectedListener {
    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
        if (!isUpdating()) onSelected(position)
    }

    override fun onNothingSelected(parent: AdapterView<*>?) = Unit
}
