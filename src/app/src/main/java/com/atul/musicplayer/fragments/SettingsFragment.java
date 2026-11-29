package com.atul.musicplayer.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.atul.musicplayer.MPConstants;
import com.atul.musicplayer.MPPreferences;
import com.atul.musicplayer.R;
import com.atul.musicplayer.activities.FolderDialog;
import com.atul.musicplayer.adapter.AccentAdapter;
import com.atul.musicplayer.helper.ThemeHelper;
import com.atul.musicplayer.model.Folder;
import com.atul.musicplayer.viewmodel.MainViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;

public class SettingsFragment extends Fragment implements View.OnClickListener {

    private MainViewModel viewModel;
    private RecyclerView accentView;
    private boolean state;
    private boolean autoPlayState;

    private List<Folder> folderList;
    private MaterialToolbar toolbar;
    private FolderDialog folderDialog;

    public SettingsFragment() {
        // Unused
    }

    public static SettingsFragment newInstance() {
        return new SettingsFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        mFolderPicker = registerForActivityResult(
                new ActivityResultContracts.OpenDocumentTree(),
                uri -> {
                    if (uri == null) return;
                    try {
                        requireActivity().getContentResolver().takePersistableUriPermission(
                                uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignored) {}
                    String docId = android.provider.DocumentsContract.getTreeDocumentId(uri);
                    String path = null;
                    if (docId != null && docId.startsWith("primary:")) {
                        path = "/sdcard/" + docId.substring("primary:".length());
                    }
                    List<String> list = new ArrayList<>();
                    if (path != null) list.add(path);
                    MPPreferences.storeIncludedFolders(requireActivity().getApplicationContext(), list);
                    Toast.makeText(requireActivity(), "Carpeta guardada: " + path, Toast.LENGTH_LONG).show();
                    refreshMediaLibrary();
                }
        );
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        viewModel.getFolderList().observe(requireActivity(), folders -> {
            if (folderList == null)
                folderList = new ArrayList<>();
            folderList.clear();
            folderList.addAll(folders);
        });

        SwitchMaterial switchMaterial = view.findViewById(R.id.album_switch);
        SwitchMaterial autoPlaySwitch = view.findViewById(R.id.auto_play_switch);
        accentView = view.findViewById(R.id.accent_view);
        toolbar = view.findViewById(R.id.toolbar);

        LinearLayout accentOption = view.findViewById(R.id.accent_option);
        LinearLayout albumOption = view.findViewById(R.id.album_options);
        LinearLayout folderOption = view.findViewById(R.id.folder_options);
        LinearLayout refreshOption = view.findViewById(R.id.refresh_options);

        state = MPPreferences.getAlbumRequest(requireActivity().getApplicationContext());
        autoPlayState = MPPreferences.getAutoPlay(requireActivity().getApplicationContext());
        switchMaterial.setChecked(state);
        autoPlaySwitch.setChecked(autoPlayState);

        accentView.setLayoutManager(new LinearLayoutManager(getActivity(), RecyclerView.HORIZONTAL, false));
        accentView.setAdapter(new AccentAdapter(getActivity()));

        accentOption.setOnClickListener(this);
        albumOption.setOnClickListener(this);
        switchMaterial.setOnClickListener(this);
        autoPlaySwitch.setOnClickListener(this);
        folderOption.setOnClickListener(this);
        refreshOption.setOnClickListener(this);
        view.findViewById(R.id.review_options).setOnClickListener(this);

        setUpOptions();

        return view;

    }

    private void setUpOptions() {
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();

            if (id == R.id.github) {
                startActivity(new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(MPConstants.GITHUB_REPO_URL)
                ));
                return true;
            }

            return false;
        });
        toolbar.setNavigationOnClickListener(v -> requireActivity().finish());
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();

        if (id == R.id.accent_option) {
            int visibility = (accentView.getVisibility() == View.VISIBLE) ? View.GONE : View.VISIBLE;
            accentView.setVisibility(visibility);
        } else if (id == R.id.album_options)
            setAlbumRequest();

        else if (id == R.id.album_switch)
            setAlbumRequest();

        else if (id == R.id.auto_play_switch)
            setAutoPlay();

        else if (id == R.id.folder_options)
            pickMusicFolder();

        else if (id == R.id.refresh_options)
            refreshMediaLibrary();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (folderDialog != null)
            folderDialog.dismiss();
    }

    private ActivityResultLauncher<android.net.Uri> mFolderPicker;

    private void pickMusicFolder() {
        mFolderPicker.launch(null);
    }

    private void showFolderSelectionDialog() {
        if (folderList != null) {
            folderDialog = new FolderDialog(requireActivity(), folderList);
            folderDialog.show();

            folderDialog.setOnDismissListener(dialog -> refreshMediaLibrary());
        } else {
            Toast.makeText(requireActivity(), R.string.folder_list_missing, Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshMediaLibrary() {
        Toast.makeText(requireActivity(), R.string.refreshing_media_library, Toast.LENGTH_SHORT).show();
        com.atul.musicplayer.helper.MusicLibraryHelper.clearCache(requireActivity().getApplicationContext());
        MPConstants.musicSelectListener.refreshMediaLibrary();
    }

    private void setAlbumRequest() {
        MPPreferences.storeAlbumRequest(requireActivity().getApplicationContext(), (!state));
        ThemeHelper.applySettings(getActivity());
    }

    private void setAutoPlay() {
        MPPreferences.storeAutoPlay(requireActivity().getApplicationContext(), (!autoPlayState));
    }

    private void setUpRateReview() {
        startActivity(new Intent(Intent.ACTION_VIEW).setData(Uri.parse(MPConstants.PLAY_STORE_LINK)));
    }
}