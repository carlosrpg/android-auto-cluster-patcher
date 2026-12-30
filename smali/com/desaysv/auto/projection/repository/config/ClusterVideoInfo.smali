.class public final Lcom/desaysv/auto/projection/repository/config/ClusterVideoInfo;
.super Ljava/lang/Object;
.source "ClusterVideoInfo.java"

# interfaces
.implements Lcom/desaysv/auto/projection/repository/config/IVideoInfo;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public getMarginHorizontal()[I
    .locals 1

    const/4 v0, 0x2

    new-array v0, v0, [I
    fill-array-data v0, :array_0

    return-object v0

    :array_0
    .array-data 4
        0x0
        0x0
    .end array-data
.end method

.method public getMarginVertical()[I
    .locals 1

    const/4 v0, 0x2

    new-array v0, v0, [I
    fill-array-data v0, :array_0

    return-object v0

    :array_0
    .array-data 4
        0x168
        0x0
    .end array-data
.end method

.method public getRealDensity()[I
    .locals 1

    const/4 v0, 0x2

    new-array v0, v0, [I
    fill-array-data v0, :array_0

    return-object v0

    :array_0
    .array-data 4
        0xa0
        0xa0
    .end array-data
.end method

.method public getScaleDensity()[I
    .locals 1

    const/4 v0, 0x2

    new-array v0, v0, [I
    fill-array-data v0, :array_0

    return-object v0

    :array_0
    .array-data 4
        0xa0
        0xa0
    .end array-data
.end method

.method public getVideoCodecResolutionType()[Lcom/google/android/projection/proto/Protos$VideoCodecResolutionType;
    .locals 4

    const/4 v0, 0x2

    new-array v0, v0, [Lcom/google/android/projection/proto/Protos$VideoCodecResolutionType;

    const/4 v1, 0x0

    sget-object v2, Lcom/google/android/projection/proto/Protos$VideoCodecResolutionType;->VIDEO_1920x1080:Lcom/google/android/projection/proto/Protos$VideoCodecResolutionType;

    aput-object v2, v0, v1

    const/4 v1, 0x1

    sget-object v3, Lcom/google/android/projection/proto/Protos$VideoCodecResolutionType;->VIDEO_1280x720:Lcom/google/android/projection/proto/Protos$VideoCodecResolutionType;

    aput-object v3, v0, v1

    return-object v0
.end method

.method public getVideoScaleFactor(II)F
    .locals 1

    const/high16 v0, 0x3f800000    # 1.0f

    return v0
.end method
