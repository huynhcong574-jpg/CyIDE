package dev.cyide.files.module.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import dev.cyide.files.provider.PreferencesManager
import dev.cyide.app.databinding.ActivitySettingsBinding

class SettingActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Settings"
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.switchShowHidden.isChecked = PreferencesManager.showHidden(this)
        binding.switchConfirmDelete.isChecked = PreferencesManager.confirmDelete(this)

        binding.switchShowHidden.setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setShowHidden(this, checked)
        }
        binding.switchConfirmDelete.setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setConfirmDelete(this, checked)
        }
    }
}
