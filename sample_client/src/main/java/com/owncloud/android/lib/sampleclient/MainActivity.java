/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2023-2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-FileCopyrightText: 2026 Daniele Verducci <daniele.verducci@nextcloud.com>
 * SPDX-FileCopyrightText: 2023 Tobias Kaminsky <tobias@kaminsky.me>
 * SPDX-FileCopyrightText: 2015 ownCloud Inc.
 * SPDX-FileCopyrightText: 2015 David A. Velasco <dvelasco@solidgear.es>
 * SPDX-FileCopyrightText: 2025 TSI-mc <surinder.kumar@t-systems.com>
 * SPDX-License-Identifier: MIT
 */
package com.owncloud.android.lib.sampleclient;

import android.app.Activity;
import android.content.res.AssetManager;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.nextcloud.common.NextcloudClient;
import com.owncloud.android.lib.common.OwnCloudClient;
import com.owncloud.android.lib.common.OwnCloudClientFactory;
import com.owncloud.android.lib.common.OwnCloudCredentialsFactory;
import com.owncloud.android.lib.common.network.OnDatatransferProgressListener;
import com.owncloud.android.lib.common.operations.OnRemoteOperationListener;
import com.owncloud.android.lib.common.operations.RemoteOperation;
import com.owncloud.android.lib.common.operations.RemoteOperationResult;
import com.owncloud.android.lib.resources.files.DownloadFileRemoteOperation;
import com.owncloud.android.lib.resources.files.FileUtils;
import com.owncloud.android.lib.resources.files.ReadFolderRemoteOperation;
import com.owncloud.android.lib.resources.files.RemoveFileRemoteOperation;
import com.owncloud.android.lib.resources.files.UploadFileRemoteOperation;
import com.owncloud.android.lib.resources.files.model.RemoteFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import okhttp3.Credentials;

public class MainActivity extends Activity implements OnRemoteOperationListener, OnDatatransferProgressListener {

    private static final String TAG = MainActivity.class.getCanonicalName();

    private Handler mHandler;

    private OwnCloudClient mOwnCloudClient;

    private NextcloudClient mNextcloudClient;

    private FilesArrayAdapter mFilesAdapter;

    private ImageView mFrame;

    /**
     * Called when the activity is first created.
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);

        mHandler = new Handler();

        Uri serverUri = Uri.parse(getString(R.string.server_base_url));
        // We are in the process of migrating from OwnCloudClient to NextcloudClient. Some operations, like RefreshOperation
        // and UploadOperation, still rely on OwnCloudClient, but this will change in the future.
        mOwnCloudClient = OwnCloudClientFactory.createOwnCloudClient(serverUri, this, true);
        mOwnCloudClient.setCredentials(
                OwnCloudCredentialsFactory.newBasicCredentials(
                        getString(R.string.username),
                        getString(R.string.password)
                )
        );
        mOwnCloudClient.setUserId(getString(R.string.username));

        // NextcloudClient is the updated client, and that's what should be used wherever possible.
        mNextcloudClient = OwnCloudClientFactory.createNextcloudClient(
                serverUri,
                getString(R.string.username),
                Credentials.basic(getString(R.string.username), getString(R.string.password)),
                this,
                true
        );

        mFilesAdapter = new FilesArrayAdapter(this, R.layout.file_in_list);
        ((ListView) findViewById(R.id.list_view)).setAdapter(mFilesAdapter);

        // TODO move to background thread or task
        AssetManager assets = getAssets();
        try {
            String sampleFileName = getString(R.string.sample_file_name);
            File upFolder = new File(getCacheDir(), getString(R.string.upload_folder_path));
            upFolder.mkdir();
            File upFile = new File(upFolder, sampleFileName);
            FileOutputStream fos = new FileOutputStream(upFile);
            InputStream is = assets.open(sampleFileName);
            int count = 0;
            byte[] buffer = new byte[1024];
            while ((count = is.read(buffer, 0, buffer.length)) >= 0) {
                fos.write(buffer, 0, count);
            }
            is.close();
            fos.close();
        } catch (IOException e) {
            Toast.makeText(this, R.string.error_copying_sample_file, Toast.LENGTH_SHORT).show();
            Log.e(TAG, getString(R.string.error_copying_sample_file), e);
        }

        mFrame = findViewById(R.id.frame);
    }


    @Override
    public void onDestroy() {
        File upFolder = new File(getCacheDir(), getString(R.string.upload_folder_path));
        new File(upFolder, getString(R.string.sample_file_name)).delete();
        upFolder.delete();
        super.onDestroy();
    }


    public void onClickHandler(View button) {
        int id = button.getId();
        if (id != R.id.button_delete_local && !isSetupComplete()) {
            Toast.makeText(this, R.string.error_missing_setup, Toast.LENGTH_LONG).show();
            return;
        }
        if (id == R.id.button_refresh) {
            startRefresh();
        } else if (id == R.id.button_upload) {
            startUpload();
        } else if (id == R.id.button_delete_remote) {
            startRemoteDeletion();
        } else if (id == R.id.button_download) {
            startDownload();
        } else if (id == R.id.button_delete_local) {
            startLocalDeletion();
        } else {
            Toast.makeText(this, R.string.youre_doing_it_wrong, Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isSetupComplete() {
        return !getString(R.string.server_base_url).isEmpty()
                && !getString(R.string.username).isEmpty()
                && !getString(R.string.password).isEmpty();
    }

    private File getSampleFile() {
        File upFolder = new File(getCacheDir(), getString(R.string.upload_folder_path));
        return new File(upFolder, getString(R.string.sample_file_name));
    }

    private File getDownloadedFile() {
        File downFolder = new File(getCacheDir(), getString(R.string.download_folder_path));
        return new File(downFolder, getString(R.string.sample_file_name));
    }

    private void startRefresh() {
        ReadFolderRemoteOperation refreshOperation = new ReadFolderRemoteOperation(FileUtils.PATH_SEPARATOR);
        refreshOperation.execute(mOwnCloudClient, this, mHandler);
    }

    private void startUpload() {
        File fileToUpload = getSampleFile();
        String remotePath = FileUtils.PATH_SEPARATOR + fileToUpload.getName();
        String mimeType = getString(R.string.sample_file_mimetype);

        // Get the last modification date of the file from the file system
        long timeStamp = fileToUpload.lastModified() / 1000;

        UploadFileRemoteOperation uploadOperation =
                new UploadFileRemoteOperation(
                        fileToUpload.getAbsolutePath(),
                        remotePath,
                        mimeType,
                        timeStamp
                );
        uploadOperation.addDataTransferProgressListener(this);
        uploadOperation.execute(mOwnCloudClient, this, mHandler);
    }

    private void startRemoteDeletion() {
        String remotePath = FileUtils.PATH_SEPARATOR + getSampleFile().getName();
        RemoveFileRemoteOperation removeOperation = new RemoveFileRemoteOperation(remotePath);
        removeOperation.execute(mOwnCloudClient, this, mHandler);
    }

    private void startDownload() {
        File downFolder = new File(getCacheDir(), getString(R.string.download_folder_path));
        downFolder.mkdir();
        File sampleFile = getSampleFile();
        String remotePath = FileUtils.PATH_SEPARATOR + sampleFile.getName();
        DownloadFileRemoteOperation downloadOperation =
                new DownloadFileRemoteOperation(remotePath, downFolder.getAbsolutePath(), sampleFile.length());
        downloadOperation.addProgressListener(this);
        // NextcloudClient has no asynchronous execute(): run on a worker thread and post the result back
        new Thread(() -> {
            RemoteOperationResult<Object> result = downloadOperation.execute(mNextcloudClient);
            mHandler.post(() -> onRemoteOperationFinish(downloadOperation, result));
        }).start();
    }

    @SuppressWarnings("deprecation")
    private void startLocalDeletion() {
        File downloadedFile = getDownloadedFile();
        if (!downloadedFile.exists()) {
            Toast.makeText(this, R.string.error_no_local_file, Toast.LENGTH_SHORT).show();
        } else if (!downloadedFile.delete() && downloadedFile.exists()) {
            Toast.makeText(this, R.string.error_deleting_local_file, Toast.LENGTH_SHORT).show();
        } else {
            ((TextView) findViewById(R.id.download_progress)).setText("0%");
            mFrame.setImageDrawable(null);
        }
    }

    @Override
    public void onRemoteOperationFinish(RemoteOperation operation, RemoteOperationResult result) {
        if (!result.isSuccess()) {
            Toast.makeText(
                    this,
                    getString(R.string.operation_failed, result.getLogMessage(this)),
                    Toast.LENGTH_LONG
            ).show();
            Log.e(TAG, result.getLogMessage(this), result.getException());

        } else if (operation instanceof ReadFolderRemoteOperation) {
            onSuccessfulRefresh((ReadFolderRemoteOperation) operation, result);

        } else if (operation instanceof UploadFileRemoteOperation) {
            onSuccessfulUpload((UploadFileRemoteOperation) operation, result);

        } else if (operation instanceof RemoveFileRemoteOperation) {
            onSuccessfulRemoteDeletion((RemoveFileRemoteOperation) operation, result);

        } else if (operation instanceof DownloadFileRemoteOperation) {
            onSuccessfulDownload((DownloadFileRemoteOperation) operation, result);

        } else {
            Toast.makeText(this, R.string.operation_succeeded, Toast.LENGTH_SHORT).show();
        }
    }

	private void onSuccessfulRefresh(ReadFolderRemoteOperation operation, RemoteOperationResult result) {
		mFilesAdapter.clear();
		List<RemoteFile> files = new ArrayList<RemoteFile>();
		for (Object obj : result.getData()) {
			files.add((RemoteFile) obj);
		}

		Iterator<RemoteFile> it = files.iterator();
		while (it.hasNext()) {
			mFilesAdapter.add(it.next());
		}

		// the first entry is the listed folder itself
		if (!mFilesAdapter.isEmpty()) {
			mFilesAdapter.remove(mFilesAdapter.getItem(0));
		}
		mFilesAdapter.notifyDataSetChanged();
	}

    private void onSuccessfulUpload(UploadFileRemoteOperation operation, RemoteOperationResult result) {
        startRefresh();
    }

    private void onSuccessfulRemoteDeletion(RemoveFileRemoteOperation operation, RemoteOperationResult result) {
        startRefresh();
        TextView progressView = findViewById(R.id.upload_progress);
        if (progressView != null) {
            progressView.setText("0%");
        }
    }

    @SuppressWarnings("deprecation")
    private void onSuccessfulDownload(DownloadFileRemoteOperation operation, RemoteOperationResult result) {
        BitmapDrawable bDraw = new BitmapDrawable(getResources(), getDownloadedFile().getAbsolutePath());
        mFrame.setImageDrawable(bDraw);
    }

    @Override
    public void onTransferProgress(long progressRate, long totalTransferredSoFar, long totalToTransfer, String fileName) {
        final long percentage = (totalToTransfer > 0 ? totalTransferredSoFar * 100 / totalToTransfer : 0);
        final boolean upload = fileName.contains(getString(R.string.upload_folder_path));
        Log.d(TAG, "progressRate " + percentage);
        mHandler.post(new Runnable() {
            @Override
            public void run() {
                TextView progressView = null;
                if (upload) {
                    progressView = findViewById(R.id.upload_progress);
                } else {
                    progressView = findViewById(R.id.download_progress);
                }
                if (progressView != null) {
                    progressView.setText(Long.toString(percentage) + "%");
                }
            }
        });
    }
}
