package com.example.medstocks.DialogFragments

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.core.content.ContextCompat
import com.example.medstocks.R
import com.example.medstocks.Utils.SortOption
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/** Bottom sheet listing every [SortOption] with the active one pre-selected. */
class SortOptionsSheet : BottomSheetDialogFragment() {

    /** Set by the host activity; invoked once the user picks an order. */
    var onSortSelected: ((SortOption) -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.sheet_sort_options, container, false)
        val group = view.findViewById<RadioGroup>(R.id.sortOptionsGroup)
        val current = SortOption.fromNameOrDefault(arguments?.getString(ARG_CURRENT))

        val tint = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.primary))
        val padding = (12 * resources.displayMetrics.density).toInt()

        SortOption.values().forEachIndexed { index, option ->
            val button = RadioButton(requireContext()).apply {
                id = View.generateViewId()
                text = getString(option.labelRes)
                textSize = 15f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.textPrimary))
                setPadding(padding, padding, padding, padding)
                buttonTintList = tint
                isChecked = option == current
                tag = index
            }
            group.addView(
                button,
                RadioGroup.LayoutParams(
                    RadioGroup.LayoutParams.MATCH_PARENT,
                    RadioGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        group.setOnCheckedChangeListener { _, checkedId ->
            val index = group.findViewById<RadioButton>(checkedId)?.tag as? Int ?: return@setOnCheckedChangeListener
            onSortSelected?.invoke(SortOption.values()[index])
            dismiss()
        }

        return view
    }

    companion object {
        private const val ARG_CURRENT = "currentSort"

        fun newInstance(current: SortOption): SortOptionsSheet = SortOptionsSheet().apply {
            arguments = Bundle().apply { putString(ARG_CURRENT, current.name) }
        }
    }
}
