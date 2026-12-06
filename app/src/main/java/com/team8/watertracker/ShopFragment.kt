package com.team8.watertracker

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.team8.watertracker.data.Animal
import com.team8.watertracker.data.FOREST_CAPACITY
import com.team8.watertracker.data.WaterRepository
import com.team8.watertracker.data.applesShort
import kotlinx.coroutines.launch

/** 상점: 목표 달성으로 받은 사과로 동물을 사서 내 숲에 데려감 */
class ShopFragment : Fragment(R.layout.fragment_shop) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // 디버그용: Android Studio ▶(디버그 빌드)에서만 보임. 발표 시연 때 사과가 모자라지 않게
        if (requireContext().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            view.findViewById<Button>(R.id.btnDebugApples).apply {
                isVisible = true
                setOnClickListener {
                    viewLifecycleOwner.lifecycleScope.launch {
                        WaterRepository(requireContext()).addDebugApples()
                        render()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewLifecycleOwner.lifecycleScope.launch { render() }
    }

    private suspend fun render() {
        val repository = WaterRepository(requireContext())
        repository.settleApples()
        val apples = repository.appleBalance()
        val owned = repository.ownedAnimals().groupingBy { it.animal }.eachCount()
        val root = view ?: return
        root.findViewById<TextView>(R.id.tvShopApples).text = getString(R.string.shop_apples, apples)
        val list = root.findViewById<LinearLayout>(R.id.shopList)
        list.removeAllViews()
        Animal.entries.forEach { animal ->
            val card = layoutInflater.inflate(R.layout.item_shop_animal, list, false)
            val short = applesShort(apples, animal.price)
            card.findViewById<TextView>(R.id.tvAnimalEmoji).text = animal.emoji
            card.findViewById<TextView>(R.id.tvAnimalName).text = animal.label
            card.findViewById<TextView>(R.id.tvAnimalInfo).text = getString(R.string.shop_info, animal.price, owned[animal] ?: 0)
            card.findViewById<TextView>(R.id.tvAnimalShort).apply {
                isVisible = short > 0
                text = getString(R.string.shop_short, short)
            }
            card.findViewById<Button>(R.id.btnBuy).apply {
                isEnabled = short == 0
                contentDescription = "${animal.label} ${getString(R.string.shop_buy)}"
                setOnClickListener { confirmBuy(animal) }
            }
            list.addView(card)
        }
    }

    private fun confirmBuy(animal: Animal) {
        AlertDialog.Builder(requireContext())
            .setMessage(getString(R.string.shop_confirm, animal.emoji, animal.labelWithObject, animal.price))
            .setPositiveButton(R.string.shop_confirm_yes) { _, _ -> buy(animal) }
            .setNegativeButton(R.string.shop_cancel, null)
            .show()
    }

    private fun buy(animal: Animal) {
        viewLifecycleOwner.lifecycleScope.launch {
            val toForest = WaterRepository(requireContext()).buyAnimal(animal)
            render()
            if (toForest == null) {
                Toast.makeText(requireContext(), R.string.shop_not_enough, Toast.LENGTH_SHORT).show()
                return@launch
            }
            AlertDialog.Builder(requireContext())
                .setTitle(if (toForest) R.string.shop_bought_title else R.string.shop_bought_stored_title)
                .setMessage(
                    getString(
                        if (toForest) R.string.shop_bought_message else R.string.shop_bought_stored_message,
                        animal.emoji, animal.label, FOREST_CAPACITY,
                    )
                )
                .setPositiveButton(R.string.shop_go_forest) { _, _ ->
                    requireActivity().findViewById<BottomNavigationView>(R.id.bottomNav).selectedItemId = R.id.navForest
                }
                .setNegativeButton(R.string.shop_keep_browsing, null)
                .show()
        }
    }
}
