package ru.kgu.taskcalendar

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.time.LocalDate

data class CalendarDay(
    val date: LocalDate?,
    val dayOfMonth: Int = 0,
    val hasTasks: Boolean = false,
    val isSelected: Boolean = false
)

class CalendarAdapter(
    private var days: List<CalendarDay>,
    private val onDayClick: (LocalDate) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {

    class DayViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvDay: TextView = itemView.findViewById(R.id.tvDay)
        val tvDot: TextView = itemView.findViewById(R.id.tvDot)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)
        return DayViewHolder(view)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        val day = days[position]

        if (day.date == null) {
            holder.tvDay.text = ""
            holder.tvDay.background = null
            holder.tvDay.setTextColor(Color.TRANSPARENT)
            holder.tvDot.visibility = View.INVISIBLE
            holder.itemView.setOnClickListener(null)
            return
        }

        holder.tvDay.text = day.dayOfMonth.toString()
        holder.tvDot.visibility = if (day.hasTasks) View.VISIBLE else View.INVISIBLE

        if (day.isSelected) {
            holder.tvDay.setBackgroundResource(R.drawable.bg_day_selected)
            holder.tvDay.setTextColor(Color.WHITE)
        } else {
            holder.tvDay.background = null
            holder.tvDay.setTextColor(Color.BLACK)
        }

        holder.itemView.setOnClickListener {
            day.date?.let(onDayClick)
        }
    }

    override fun getItemCount(): Int = days.size

    fun submitList(newDays: List<CalendarDay>) {
        days = newDays
        notifyDataSetChanged()
    }
}