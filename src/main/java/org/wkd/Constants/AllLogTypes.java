/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Enum.java to edit this template
 */
package org.wkd.Constants;

/**
 *
 * @author jacko
 */
public enum AllLogTypes{    
    loggerManagerExceptions,
    storeAnnouncementRecordNotCreated,
    storeAnnouncementScheduleDocumentNotCreated,
    storeSchedulablesFailedToSort,
    userPostSchedulablesFailedToSort,
    Httpwkd_Exception,
    MongoConnectorException,
    SchedulerWkdTaskAddtionFailed,
    SchedulerWkdTaskDispatchingFailed,
    SchedulerWkdAgitateException,
    SchedulerWkdAliveCheckFailed,
    schedulerTimeCoversionFailed,
    ScheduleFlavourThreadSpinnerError,
    ScheduleFlavourThreadKillError,
    ScheduleFlavourResetError,
    ScheduleFlavourThreadIsAliveCheckError,
    ScheduleFlavourGetQueueError,
    SSEChatServletSchedulerServiceException,
    undertakerServiceWithThreadsPairingFailed,
    undertakerTargetFilterError,
    undertakerCallFuntionError,
    undertakerFailedTaskTreadPareProcessingError,
    oddException,
    ABR_APIError,
    ABR_ProcessError
}
/*
using this array as ProcessBuilder input, getting
    Unrecognized option 'hls_time 6'.

[ ffmpeg, -y, -i, C:\Users\jacko\OneDrive\Documents\meWeekly_Core_unzipped\meWeekly_Core\meWeekly\Vid_React_tsc\weekly_vidplt\public\sample1080p.mp4, -filter_complex, "[0:v]split=4[v0][v1][v2][v3];[v0]scale=1080:1920[v0out];[v1]scale=720:1280[v1out];[v2]scale=240:426[v2out];[v3]scale=480:854[v3out]"  -map "[v0out]" -map 0:a? -map "[v1out]" -map 0:a? -map "[v2out]" -map 0:a? -map "[v3out]" -map 0:a? -c:v libx264 -preset fast -profile:v main -c:a aac -ar 48000  -b:v:0 1080k -b:a:0 160k -b:v:1 720k -b:a:1 128k -b:v:2 240k -b:a:2 64k -b:v:3 480k -b:a:3 96k, -hls_time 6, -hls_playlist_type vod, -hls_flags independent_segments, -master_pl_name master.m3u8, -var_stream_map "v:0,a:0 v:1,a:1 v:2,a:2 v:3,a:3 ", -hls_segment_filename "hls/%v/seg_%03d.ts", hls/%v/index.m3u8 ];
 */