package com.railzaripov.sandevistan.client.render;

/** Immutable client-side pose sample used by the Sandevistan afterimage renderer. */
public record PlayerPoseSnapshot(
    double x,
    double y,
    double z,
    float yaw,
    float bodyYaw,
    float pitch,
    float relativeHeadYaw,
    float limbPos,
    float limbSpeed,
    int age
) {}
