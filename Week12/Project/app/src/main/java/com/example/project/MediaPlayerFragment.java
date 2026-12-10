package com.example.project;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.MediaController;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;

import java.io.IOException;

public class MediaPlayerFragment extends Fragment {
    private SwitchCompat uiSwitch;
    private TextView textView;
    private TextView start, duration, end;
    private SeekBar seekBar;
    private Button button;
    private View customLayout;
    private View controlView;
    private MediaController controller;
    private boolean prepared = false;
    private MediaPlayerManager manager;
    private String[] NAME = {"코난", "Lemon Tree", "풍문으로 들었소", "헤어졌다 만났다"};
    private int type = 1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable updater = new Runnable() {
        @Override
        public void run() {
            if (prepared && manager.isPlaying()) {
                updateUI();
                handler.postDelayed(this, 500);
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_mediaplayer, container, false);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // [수정] manager를 만들지 않으면 NullPointerException 발생
        manager = new MediaPlayerManager();

        uiSwitch = view.findViewById(R.id.toggle);
        textView = view.findViewById(R.id.textView);
        start = view.findViewById(R.id.start);
        duration = view.findViewById(R.id.duration);
        end = view.findViewById(R.id.end);
        seekBar = view.findViewById(R.id.seekBar);
        button = view.findViewById(R.id.button);
        customLayout = view.findViewById(R.id.customLayout);
        controlView = view.findViewById(R.id.controller);
        setupController();
        setupSwitch();
        setupButton();
        setSeekBar();
        addMenu();
        loadSource(type);
    }

    private void loadSource(int type) {
        // [수정] 새 곡을 불러오기 전에 상태 초기화
        prepared = false;
        handler.removeCallbacks(updater);

        // [수정] IOException 처리
        try {
            manager.load(requireContext(), type, new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    // [수정] 준비 완료 표시 + 화면 갱신
                    prepared = true;
                    textView.setText(NAME[type - 1]);
                    updateUI();
                }
            });
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(requireContext(), "음원을 불러오지 못했습니다", Toast.LENGTH_SHORT).show();
        }
    }

    private void addMenu() {
        // [수정] getViewLifecycleOwner()를 넘겨야 화면이 다시 만들어질 때 메뉴가 중복 등록되지 않음
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.menu, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                int id = menuItem.getItemId();
                if (id == R.id.item1) {
                    type = 1;
                } else if (id == R.id.item2) {
                    type = 2;
                } else if (id == R.id.item3) {
                    type = 3;
                } else if (id == R.id.item4) {
                    type = 4;
                } else {
                    return false;
                }
                menuItem.setChecked(true);
                // [수정] 메뉴에서 곡을 바꾸면 실제로 새 곡을 불러옴
                loadSource(type);
                return true;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private void setSeekBar() {
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && prepared) {
                    manager.seekTo(progress);
                    duration.setText(TimeUtil.convert(progress));
                    textView.setText(NAME[type - 1]);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });
    }

    private void setupButton() {
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (prepared) {
                    if (manager.isPlaying()) {
                        manager.pause();
                        handler.removeCallbacks(updater);
                    } else {
                        manager.play();
                        handler.post(updater);
                    }
                    updateUI();
                }
            }
        });
    }

    private void updateUI() {
        if (prepared) {
            int position = manager.getDuration();
            int current = manager.getCurrentPosition();
            seekBar.setMax(position);
            seekBar.setProgress(current);
            start.setText("00:00");
            duration.setText(TimeUtil.convert(current));
            end.setText(TimeUtil.convert(position));
            button.setText(manager.isPlaying() ? "정지" : "재생");
        }
    }

    private void setupSwitch() {
        uiSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(@NonNull CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    customLayout.setVisibility(GONE);
                    controlView.setVisibility(VISIBLE);
                    controller.show(0);
                } else {
                    customLayout.setVisibility(VISIBLE);
                    controlView.setVisibility(GONE);
                    controller.hide();
                }
            }
        });
    }

    private void setupController() {
        // [수정] 기본 컨트롤러가 실제 manager를 조작하도록 연결 (전부 0/false 반환하던 부분)
        MediaController.MediaPlayerControl control = new MediaController.MediaPlayerControl() {
            @Override
            public boolean canPause() {
                return true;
            }

            @Override
            public boolean canSeekBackward() {
                return true;
            }

            @Override
            public boolean canSeekForward() {
                return true;
            }

            @Override
            public int getAudioSessionId() {
                return 0;
            }

            @Override
            public int getBufferPercentage() {
                return 0;
            }

            @Override
            public int getCurrentPosition() {
                return prepared ? manager.getCurrentPosition() : 0;
            }

            @Override
            public int getDuration() {
                return prepared ? manager.getDuration() : 0;
            }

            @Override
            public boolean isPlaying() {
                return prepared && manager.isPlaying();
            }

            @Override
            public void pause() {
                if (prepared) {
                    manager.pause();
                    handler.removeCallbacks(updater);
                    updateUI();
                }
            }

            @Override
            public void seekTo(int pos) {
                if (prepared) {
                    manager.seekTo(pos);
                    updateUI();
                }
            }

            @Override
            public void start() {
                if (prepared) {
                    manager.play();
                    handler.post(updater);
                    updateUI();
                }
            }
        };
        controller = new MediaController(requireContext());
        controller.setAnchorView(controlView);
        controller.setMediaPlayer(control);
    }

    // [추가] 화면이 사라질 때 갱신 중지 (화면 없는 상태에서 updateUI 호출 방지)
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(updater);
        prepared = false;
        if (manager != null && manager.isPlaying()) {
            manager.pause();
        }
    }
}