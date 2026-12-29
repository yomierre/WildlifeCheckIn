package com.example.wildlifecheckin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class SightingAdapter(
    private var isAdmin: Boolean,
    private val onEditClick: (Sighting) -> Unit
) : RecyclerView.Adapter<SightingAdapter.ViewHolder>() {

    private val items = mutableListOf<Sighting>()

    fun submitList(newItems: List<Sighting>, adminMode: Boolean) {
        isAdmin = adminMode
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun upsertItem(updated: Sighting) {
        val index = items.indexOfFirst { it.id == updated.id }
        if (index >= 0) {
            items[index] = updated
            notifyItemChanged(index)
        } else {
            items.add(0, updated)
            notifyItemInserted(0)
        }
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvHeader: TextView = view.findViewById(R.id.tvItemHeader)
        val tvDetails: TextView = view.findViewById(R.id.tvItemDetails)
        val btnEdit: Button = view.findViewById(R.id.btnEditSighting)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_sighting, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvHeader.text = "${item.researcherName} • ${item.observationType}"
        holder.tvDetails.text = "${item.speciesOrHabitat}\nGPS: ${"%.5f".format(item.latitude)}, ${"%.5f".format(item.longitude)} • ${item.checkedInAt}"

        // Researchers see other researchers' entries read-only; Admins can edit
        holder.btnEdit.visibility = if (isAdmin) View.VISIBLE else View.GONE
        holder.btnEdit.setOnClickListener { onEditClick(item) }
    }

    override fun getItemCount(): Int = items.size
}