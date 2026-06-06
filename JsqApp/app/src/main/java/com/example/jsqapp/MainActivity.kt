package com.example.jsqapp

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.jsqapp.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private data class NavItem(
        val container: LinearLayout,
        val label: TextView,
        val fragment: () -> Fragment
    )

    private lateinit var navItems: List<NavItem>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        navItems = listOf(
            NavItem(binding.navHome, binding.tvNavHome) { HomeFragment() },
            NavItem(binding.navCalculator, binding.tvNavCalculator) { CalculatorFragment() },
            NavItem(binding.navWeather, binding.tvNavWeather) { WeatherFragment() },
            NavItem(binding.navSensor, binding.tvNavSensor) { SensorFragment() }
        )

        navItems.forEachIndexed { index, item ->
            item.container.setOnClickListener { selectTab(index) }
        }

        if (savedInstanceState == null) {
            selectTab(1)
        }
    }

    private fun selectTab(index: Int) {
        val activeColor = ContextCompat.getColor(this, R.color.green_primary)
        val inactiveColor = ContextCompat.getColor(this, R.color.nav_inactive)

        navItems.forEachIndexed { i, item ->
            item.label.setTextColor(if (i == index) activeColor else inactiveColor)
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, navItems[index].fragment())
            .commit()
    }
}
