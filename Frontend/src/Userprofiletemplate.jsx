
import React, { useState, useEffect, useCallback } from "react"
import { useNavigate } from "react-router-dom"

import {
  getCurrentUser,
  getUsers,
  getFollowers,
  getFollowing,
  followUser,
  unfollowUser,
  removeFollower,
  updateUserProfile,
  deletePost,
  deleteReel,
  getPostComments,
  togglePostLike,
  togglePostSave,
  toggleReelLike,
  getFollowStatus,
  getFollowRequests,
  acceptFollowRequest,
  rejectFollowRequest,
  updateAccountPrivacy,
  requestMyAccountDeletionOtp,
  deleteMyAccount,
  submitReport
} from "./services/api"

function Userprofiletemplate({
  Userprofiledata,
  userPosts,
  setfollowing,
  userreels,
  onDeletePost,
  onDeleteReel
}) {

  const [edit, setedit] = useState(false)
  const [editLoading, setEditLoading] = useState(false)
  const [deleteOtpSent, setDeleteOtpSent] = useState(false)
  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false)
  const [deleteOtpModalOpen, setDeleteOtpModalOpen] = useState(false)
  const [deleteAccountOtp, setDeleteAccountOtp] = useState("")
  const [deleteAccountResendIn, setDeleteAccountResendIn] = useState(0)
  const [deleteAccountLoading, setDeleteAccountLoading] = useState(false)
  const [deleteAccountError, setDeleteAccountError] = useState("")
  const [deleteAccountMessage, setDeleteAccountMessage] = useState("")
  const [activeTab, setactiveTab] = useState("posts")
  const navigate = useNavigate()

  const [selectedPost, setselectedPost] = useState(null)
  const [postOptionsOpen, setPostOptionsOpen] = useState(false)
  const [postOptionsError, setPostOptionsError] = useState("")
  const [deletingProfilePost, setDeletingProfilePost] = useState(false)
  const [selectedPostComments, setSelectedPostComments] = useState([])
  const [commentsError, setCommentsError] = useState("")
  const [postActionError, setPostActionError] = useState("")
  const [selectedReel, setselectedReel] = useState(null)
  const [reelOptionsOpen, setReelOptionsOpen] = useState(false)
  const [deletingProfileReel, setDeletingProfileReel] = useState(false)
  const [reelOptionsError, setReelOptionsError] = useState("")
  const [reelActionError, setReelActionError] = useState("")

  const [showfollow, setshowfollow] = useState(false)
  const [follow, setfollow] = useState("followers")

  const [profile, setprofile] = useState(Userprofiledata)
  const [profileBeforeEdit, setProfileBeforeEdit] = useState(Userprofiledata)

  const [currentBackendUser, setCurrentBackendUser] = useState(null)
  const [backendUsers, setBackendUsers] = useState([])
  const [backendFollowers, setBackendFollowers] = useState([])
  const [backendFollowing, setBackendFollowing] = useState([])
  const [currentUserFollowing, setCurrentUserFollowing] = useState([])

  const [loadingFollow, setLoadingFollow] = useState(false)
  const [followError, setFollowError] = useState("")
  const [profileSaveError, setProfileSaveError] = useState("")
  const [profileSaveMessage, setProfileSaveMessage] = useState("")
  const [followStatus, setFollowStatus] = useState("NONE")
  const [incomingRequests, setIncomingRequests] = useState([])

  async function reportAccount() {
    const reason = window.prompt("Report reason: SPAM, HARASSMENT, INAPPROPRIATE_CONTENT, IMPERSONATION, FAKE_ACCOUNT, OTHER", "FAKE_ACCOUNT")
    if (!reason) return
    try { await submitReport("USER", Userprofiledata.backendUserId, reason.trim().toUpperCase()); window.alert("Report submitted for review.") }
    catch (error) { setFollowError(error.message || "Could not submit report.") }
  }

  useEffect(() => {
    if (deleteAccountResendIn <= 0) return undefined
    const timer = window.setTimeout(() => setDeleteAccountResendIn(value => Math.max(0, value - 1)), 1000)
    return () => window.clearTimeout(timer)
  }, [deleteAccountResendIn])

  // Update profile when selected profile changes
  useEffect(() => {
    setprofile(Userprofiledata)
    setProfileBeforeEdit(Userprofiledata)
    setselectedPost(null)
    setPostOptionsOpen(false)
    setselectedReel(null)
    setReelOptionsOpen(false)
  }, [Userprofiledata])

  useEffect(() => {
    if (!selectedPost?.id) {
      setSelectedPostComments([])
      setCommentsError("")
      return
    }
    let active = true
    setSelectedPostComments([])
    setCommentsError("")
    getPostComments(selectedPost.id)
      .then(comments => { if (active) setSelectedPostComments(comments || []) })
      .catch(error => { if (active) setCommentsError(error.message || "Could not load comments.") })
    return () => { active = false }
  }, [selectedPost?.id])

  // ================= LOAD FOLLOW DATA =================

  const loadFollowData = useCallback(async () => {

    if (!Userprofiledata?.backendUserId) return

    try {

      const currentUser = await getCurrentUser()
      setCurrentBackendUser(currentUser)
      if (Number(currentUser.id) === Number(Userprofiledata.backendUserId)) {
        setprofile(previous => ({ ...previous, user: { ...previous.user, verified: Boolean(currentUser.verified) } }))
      }

      const profiles = await getUsers()
      setBackendUsers(profiles.map(item => ({
        backendUserId: item.id,
        user: {
          id: item.id,
          username: item.username,
          name: item.name || item.username,
          profile: item.profile || "/assets/default1.jpeg"
        }
      })))

      const [
        followersData,
        followingData,
        currentFollowingData
      ] = await Promise.all([

        getFollowers(Userprofiledata.backendUserId),
        getFollowing(Userprofiledata.backendUserId),
        getFollowing(currentUser.id)

      ])

      setBackendFollowers(followersData || [])
      setBackendFollowing(followingData || [])
      setCurrentUserFollowing(currentFollowingData || [])
      setfollowing?.(currentFollowingData.map(item => Number(item.followingId)))
      const [status, requests] = await Promise.all([
        getFollowStatus(Userprofiledata.backendUserId),
        Number(currentUser.id) === Number(Userprofiledata.backendUserId) ? getFollowRequests() : Promise.resolve([])
      ])
      setFollowStatus(status)
      setIncomingRequests(requests || [])

    } catch (error) {

      console.error("Follow data error:", error)
      setFollowError(error.message)

    }

  }, [Userprofiledata?.backendUserId, setfollowing])

  useEffect(() => {
    loadFollowData()
  }, [loadFollowData])

  useEffect(() => {
    window.addEventListener("homie:verification-changed", loadFollowData)
    return () => window.removeEventListener("homie:verification-changed", loadFollowData)
  }, [loadFollowData])

  // ================= CURRENT USER =================

  const ismyprofile =
    currentBackendUser &&
    Number(currentBackendUser.id) ===
    Number(Userprofiledata.backendUserId)

  const followuser = Number(Userprofiledata.backendUserId)

  const isfollowing = currentUserFollowing.some(
    item => Number(item.followingId) === followuser
  )
  const canViewPrivateContent = !profile?.user?.privateAccount || ismyprofile || isfollowing

  // ================= FOLLOWERS LIST =================

  const userfollowers = backendFollowers
    .map(item =>
      backendUsers.find(
        profile =>
          Number(profile.backendUserId) === Number(item.followerId)
      )
    )
    .filter(Boolean)

  // ================= FOLLOWING LIST =================

  const userfollowing = backendFollowing
    .map(item =>
      backendUsers.find(
        profile =>
          Number(profile.backendUserId) === Number(item.followingId)
      )
    )
    .filter(Boolean)

  // ================= EDIT PROFILE =================

  async function editbtn() {
    setProfileSaveError("")
    setProfileSaveMessage("")
    setEditLoading(true)
    try {
      const actualUser = await getCurrentUser()
      if (Number(actualUser.id) !== Number(Userprofiledata.backendUserId)) return
      const latestProfile = {
        ...profile,
        user: {
          ...profile.user,
          username: actualUser.username,
          name: actualUser.name || actualUser.username,
          bio: actualUser.bio || "",
          profile: actualUser.profile || "/assets/default1.jpeg",
          privateAccount: Boolean(actualUser.privateAccount)
        }
      }
      setprofile(latestProfile)
      setProfileBeforeEdit(latestProfile)
      setDeleteOtpSent(false)
      setDeleteAccountOtp("")
      setDeleteAccountResendIn(0)
      setDeleteAccountError("")
      setDeleteAccountMessage("")
      setedit(true)
    } catch (error) {
      setProfileSaveError(error.message || "Could not load your profile settings.")
    } finally {
      setEditLoading(false)
    }
  }

  function logout() {
    localStorage.removeItem("token")
    localStorage.removeItem("username")
    localStorage.removeItem("email")
    window.dispatchEvent(new Event("homie:auth-changed"))
    navigate("/")
  }

  function cancelbtn() {
    setedit(false)
    setProfileSaveError("")
    setprofile(profileBeforeEdit)
    setDeleteOtpSent(false)
    setDeleteAccountOtp("")
    setDeleteAccountError("")
    setDeleteAccountMessage("")
  }

  function handle(e) {
    setprofile(prev => ({
      ...prev,
      user: {
        ...prev.user,
        [e.target.name]: e.target.value
      }
    }))
  }

  function handleimage(e) {

    const selectedimage = e.target.files[0]

    if (selectedimage) {
      const reader = new FileReader()
      reader.onload = () => setprofile(prev => ({
        ...prev,
        user: { ...prev.user, [e.target.name]: reader.result }
      }))
      reader.readAsDataURL(selectedimage)
    }
  }

 const savebtn = async () => {

    setProfileSaveError("")
    setProfileSaveMessage("")

    try {

        const updated = await updateUserProfile({
            username: profile.user.username,
            name: profile.user.name,
            bio: profile.user.bio,
            profile: profile.user.profile
        })
        const privacyUpdated = await updateAccountPrivacy(Boolean(profile.user.privateAccount))

        const updatedProfile = {
          ...profile,
          user: {
            ...profile.user,
            id: updated.id,
            username: updated.username,
            name: updated.name || updated.username,
            bio: updated.bio || "",
            profile: updated.profile || "/assets/default1.jpeg",
            privateAccount: Boolean(privacyUpdated.privateAccount)
          }
        }
        setprofile(updatedProfile)
        setProfileBeforeEdit(updatedProfile)
        localStorage.setItem("username", updated.username)

        setedit(false)
        setProfileSaveMessage("Profile updated successfully.")
        window.dispatchEvent(new Event("homie:profile-changed"))

    } catch (error) {

        console.log("Profile update error:", error)
        setProfileSaveError(error.message || "Could not save profile changes.")

    }
}

  async function requestAccountDeletionCode(resend = false) {
    if (deleteAccountLoading) return
    setDeleteAccountLoading(true)
    setDeleteAccountError("")
    setDeleteAccountMessage("")
    try {
      const result = await requestMyAccountDeletionOtp()
      setDeleteOtpSent(true)
      setDeleteConfirmOpen(false)
      setDeleteOtpModalOpen(true)
      setDeleteAccountResendIn(result.resendAfterSeconds || 45)
      setDeleteAccountMessage(result.message || "A verification code was sent to your account email.")
    } catch (error) {
      setDeleteAccountError(error.message || "Could not send an account deletion code.")
    } finally {
      setDeleteAccountLoading(false)
    }
  }

  async function confirmAccountDeletion() {
    if (deleteAccountOtp.length !== 6 || deleteAccountLoading) return
    setDeleteAccountLoading(true)
    setDeleteAccountError("")
    try {
      await deleteMyAccount(deleteAccountOtp)
      sessionStorage.setItem("homie:account-deleted", "true")
      logout()
    } catch (error) {
      setDeleteAccountError(error.message || "Could not delete your account.")
      setDeleteAccountLoading(false)
    }
  }

  async function deleteSelectedProfilePost() {
    if (!selectedPost || !ismyprofile || !window.confirm("Delete this post?")) return
    setPostOptionsError("")
    setDeletingProfilePost(true)
    try {
      await deletePost(selectedPost.id)
      onDeletePost?.(selectedPost.id)
      setPostOptionsOpen(false)
      setselectedPost(null)
    } catch (error) {
      setPostOptionsError(error.message || "Could not delete this post.")
    } finally {
      setDeletingProfilePost(false)
    }
  }

  function closeSelectedPost() {
    setselectedPost(null)
    setPostOptionsOpen(false)
    setPostOptionsError("")
    setPostActionError("")
  }

  async function toggleSelectedPostLike() {
    if (!selectedPost) return
    setPostActionError("")
    try {
      setselectedPost(await togglePostLike(selectedPost.id))
    } catch (error) {
      setPostActionError(error.message || "Could not update the like.")
    }
  }

  async function toggleSelectedPostSave() {
    if (!selectedPost) return
    setPostActionError("")
    try {
      setselectedPost(await togglePostSave(selectedPost.id))
    } catch (error) {
      setPostActionError(error.message || "Could not update the saved post.")
    }
  }

  async function deleteProfileReel() {
    if (!selectedReel || !ismyprofile || !window.confirm("Delete this reel?")) return
    setReelOptionsError("")
    setDeletingProfileReel(true)
    try {
      await deleteReel(selectedReel.id)
      onDeleteReel?.(selectedReel.id)
      setReelOptionsOpen(false)
      setselectedReel(null)
    } catch (error) {
      setReelOptionsError(error.message || "Could not delete this reel.")
    } finally {
      setDeletingProfileReel(false)
    }
  }

  function closeSelectedReel() {
    setselectedReel(null)
    setReelOptionsOpen(false)
    setReelOptionsError("")
    setReelActionError("")
  }

  async function toggleSelectedReelLike() {
    if (!selectedReel) return
    setReelActionError("")
    try {
      setselectedReel(await toggleReelLike(selectedReel.id))
    } catch (error) {
      setReelActionError(error.message || "Could not update the reel like.")
    }
  }

  // ================= REFRESH FOLLOW DATA =================

  async function refreshFollowData() {
    await loadFollowData()
  }

  // ================= FOLLOW / UNFOLLOW =================

  async function followbtn() {

    if (!currentBackendUser || !Userprofiledata?.backendUserId) return
    if (ismyprofile || loadingFollow) return

    try {

      setLoadingFollow(true)
      setFollowError("")

      if (followStatus === "ACCEPTED" || followStatus === "PENDING") {

        await unfollowUser(Userprofiledata.backendUserId)

      } else {

        await followUser(Userprofiledata.backendUserId)

      }

      await refreshFollowData()

    } catch (error) {

      console.error("Follow error:", error)
      setFollowError(error.message)
      alert(error.message)

      // Reload actual database state even if request returned an error
      await refreshFollowData()

    } finally {
      setLoadingFollow(false)
    }
  }

  async function resolveRequest(requesterId, accept) {
    if (loadingFollow) return
    setLoadingFollow(true)
    setFollowError("")
    try {
      if (accept) await acceptFollowRequest(requesterId)
      else await rejectFollowRequest(requesterId)
      await refreshFollowData()
    } catch (error) { setFollowError(error.message || "Could not update follow request.") }
    finally { setLoadingFollow(false) }
  }

  // ================= REMOVE USER =================

  async function deleteuser(userid) {

    try {

      setLoadingFollow(true)

      if (follow === "followers") {
        await removeFollower(userid)
      } else if (follow === "following") {
        await unfollowUser(userid)
      }

      await refreshFollowData()

    } catch (error) {

      console.error("Remove user error:", error)
      alert(error.message)

    } finally {
      setLoadingFollow(false)
    }
  }

  // ================= UI =================

  return (

    <div
      className="container mt-4 homie-profile-page"
      style={{ maxWidth: "935px" }}
    >

      {/* PROFILE HEADER */}

      <div className="p-3 homie-profile-header">

        <div className="d-flex align-items-center homie-profile-header-row">

          <img
            src={profile.user.profile}
            alt=""
            className="rounded-circle homie-profile-picture"
            width="150"
            height="150"
            style={{ objectFit: "cover" }}
          />

          <div className="ms-5 flex-grow-1">

            <div className="d-flex align-items-center gap-3 mb-3 homie-profile-actions">

              <h4 className="mb-0">
                {profile.user.username}
                {profile.user.verified && <i className="bi bi-patch-check-fill text-primary ms-2" aria-label="Verified account" title="Verified account"></i>}
              </h4>

              {ismyprofile ? (

                <>
                  <button type="button" className="btn btn-light border fw-semibold" onClick={() => { setfollow("requests"); setshowfollow(true) }}>
                    Follow requests{incomingRequests.length ? ` (${incomingRequests.length})` : ""}
                  </button>

                  <button
                    className="btn btn-danger fw-semibold"
                    onClick={logout}
                  >
                    <i className="bi bi-box-arrow-right me-2"></i>
                    Logout
                  </button>
                </>

              ) : (
                <>
                <button
                  className="btn btn-primary fw-semibold"
                  onClick={followbtn}
                  disabled={loadingFollow || !currentBackendUser}
                >
                  {loadingFollow
                    ? "Please wait..."
                    : followStatus === "ACCEPTED"
                      ? "Following"
                      : followStatus === "PENDING"
                        ? "Requested"
                        : "Follow"}
                </button>
                <button type="button" className="btn btn-light border fw-semibold" onClick={reportAccount} disabled={!currentBackendUser}>
                  Report
                </button>
                </>

              )}

            </div>

            {/* STATS */}

            <div className="d-flex gap-4 mb-3">

              <span>
                <strong>{userPosts.length}</strong> posts
              </span>

              <span
                style={{ cursor: "pointer" }}
                onClick={() => {
                  setfollow("followers")
                  setshowfollow(true)
                }}
              >
                <strong>{backendFollowers.length}</strong>{" "}
                followers
              </span>

              <span
                style={{ cursor: "pointer" }}
                onClick={() => {
                  setfollow("following")
                  setshowfollow(true)
                }}
              >
                <strong>{backendFollowing.length}</strong>{" "}
                following
              </span>

            </div>

            {/* NAME + BIO */}

            <div>
              <strong>{profile.user.name}</strong>
              <div>{profile.user.bio}</div>
            </div>

            {ismyprofile && <button type="button" className="btn btn-light border fw-semibold mt-3 mb-2"
              onClick={editbtn} disabled={editLoading}>
              {editLoading ? "Loading profile…" : "Edit profile"}
            </button>}

            {followError && (
              <div className="text-danger small mt-2">
                {followError}
              </div>
            )}

            {profileSaveMessage && (
              <div className="text-success small mt-2">{profileSaveMessage}</div>
            )}

            {profileSaveError && (
              <div className="text-danger small mt-2">{profileSaveError}</div>
            )}

            {/* EDIT PROFILE */}

            {edit && (

              <div className="homie-edit-overlay" onClick={cancelbtn}>
              <div
                className="card border rounded-3 p-4 homie-edit-dialog"
                style={{
                  width: "100%",
                  maxWidth: "620px"
                }}
                role="dialog" aria-modal="true" aria-labelledby="edit-profile-heading"
                onClick={event => event.stopPropagation()}
              >

                <h5 id="edit-profile-heading" className="fw-bold mb-4">Edit profile</h5>

                <div className="d-flex align-items-center gap-3 mb-4 p-3 rounded-3 bg-light">
                  <img
                    src={profile.user.profile || "/assets/default1.jpeg"}
                    alt="Profile preview"
                    className="rounded-circle flex-shrink-0 homie-edit-avatar"
                    width="64"
                    height="64"
                    style={{ objectFit: "cover" }}
                  />
                  <div className="flex-grow-1">
                    <div className="fw-semibold text-truncate">{profile.user.username}</div>
                    <label htmlFor="profile-picture-input" className="btn btn-light border btn-sm mt-2">Change profile photo</label>
                    <input
                      id="profile-picture-input"
                      type="file"
                      accept="image/*"
                      className="d-none"
                      name="profile"
                      onChange={handleimage}
                    />
                  </div>
                </div>

                <div className="row align-items-center g-2 mb-3">
                  <label htmlFor="edit-username" className="col-sm-3 col-form-label fw-semibold">Username</label>
                  <div className="col-sm-9"><input id="edit-username" type="text" className="form-control" name="username" value={profile.user.username} onChange={handle} /></div>
                </div>

                <div className="row align-items-center g-2 mb-3">
                  <label htmlFor="edit-name" className="col-sm-3 col-form-label fw-semibold">Name</label>
                  <div className="col-sm-9"><input id="edit-name" type="text" className="form-control" name="name" value={profile.user.name} onChange={handle} /></div>
                </div>

                <div className="row align-items-center g-2 mb-4">
                  <label htmlFor="edit-bio" className="col-sm-3 col-form-label fw-semibold">Bio</label>
                  <div className="col-sm-9"><textarea id="edit-bio" className="form-control rounded-3" rows="3" name="bio" value={profile.user.bio} onChange={handle} /></div>
                </div>

                <div className="border rounded-3 p-3 mb-4">
                  <div className="fw-semibold mb-1">Account Privacy</div>
                  <div className="form-check form-switch mb-2">
                    <input className="form-check-input" type="checkbox" role="switch" id="edit-private-account"
                      checked={Boolean(profile.user.privateAccount)}
                      onChange={event => setprofile(previous => ({ ...previous, user: { ...previous.user, privateAccount: event.target.checked } }))} />
                    <label className="form-check-label" htmlFor="edit-private-account">
                      {profile.user.privateAccount ? "Private account" : "Public account"}
                    </label>
                  </div>
                  <small className="text-secondary">
                    {profile.user.privateAccount
                      ? "People must request to follow you before viewing private content."
                      : "Anyone can view your public content and follow you."}
                  </small>
                </div>

                {profileSaveError && <div className="text-danger small mb-3" role="alert">{profileSaveError}</div>}
                <button className="btn btn-primary w-100 rounded-3 mb-2" onClick={savebtn}>Save Changes</button>
                <button className="btn btn-light border w-100 rounded-3" onClick={cancelbtn}>Cancel</button>

                <div className="border-top mt-4 pt-3">
                  <div className="text-danger fw-semibold mb-1">Delete account</div>
                  <p className="text-muted small mb-3">Permanently remove your HOMIE account and its associated content.</p>
                  <button type="button" className="btn btn-outline-danger w-100 rounded-3" onClick={() => { setDeleteAccountError(""); if (deleteOtpSent) setDeleteOtpModalOpen(true); else setDeleteConfirmOpen(true) }} disabled={deleteAccountLoading}>{deleteOtpSent ? "Enter deletion code" : "Delete Account"}</button>
                  {!deleteOtpSent && deleteAccountError && <div className="text-danger small mt-2" role="alert">{deleteAccountError}</div>}
                </div>

              </div>
              </div>

            )}

          </div>

        </div>

      </div>

      {!canViewPrivateContent && <div className="text-center py-5 border-top">
        <i className="bi bi-lock fs-2 d-block mb-2"></i>
        <strong>This account is private.</strong>
        <div>Follow this account to see their photos and videos.</div>
      </div>}

      {canViewPrivateContent && <>
      {/* POSTS / REELS TABS */}

      <div
        className="d-flex justify-content-center border-top border-bottom mt-4"
        style={{ height: "50px" }}
      >

        <button
          className="btn rounded-0 px-5"
          onClick={() => setactiveTab("posts")}
          style={{
            borderBottom:
              activeTab === "posts"
                ? "2px solid black"
                : "2px solid transparent"
          }}
        >
          <i className="bi bi-grid-3x3"></i>
        </button>

        <button
          className="btn rounded-0 px-5"
          onClick={() => setactiveTab("reels")}
          style={{
            borderBottom:
              activeTab === "reels"
                ? "2px solid black"
                : "2px solid transparent"
          }}
        >
          <i className="bi bi-play-btn"></i>
        </button>

      </div>

      {/* POSTS */}

      {activeTab === "posts" && (

        <div className="row g-1 mt-1">

          {userPosts.map(post => (

            <div className="col-4" key={post.id}>
              <div className="position-relative w-100" style={{ aspectRatio: "1 / 1", overflow: "hidden" }}>
                <img
                  src={post.image}
                  alt=""
                  className="w-100 h-100"
                  onClick={() => setselectedPost(post)}
                  style={{
                    objectFit: "contain",
                    objectPosition: "center center",
                    cursor: "pointer"
                  }}
                />
              </div>
            </div>

          ))}

        </div>

      )}

      {/* REELS */}

      {activeTab === "reels" && (

        <div className="row g-1 mt-1">

          {userreels.map(reel => (

            <div className="col-4" key={reel.id}>
              <div className="position-relative w-100" style={{ aspectRatio: "1 / 1", overflow: "hidden" }}>
                <video
                  src={reel.video}
                  className="w-100 h-100"
                  preload="metadata"
                  onClick={() => {
                    setReelOptionsError("")
                    setReelActionError("")
                    setselectedReel(reel)
                  }}
                  style={{ objectFit: "cover", cursor: "pointer" }}
                />
              </div>
            </div>

          ))}

        </div>

      )}
      </>}

      {/* POST POPUP */}

      {selectedPost && (

        <div
          className="position-fixed top-0 start-0 w-100 h-100 d-flex justify-content-center align-items-center"
          style={{ backgroundColor: "rgba(0,0,0,0.65)", zIndex: 2000, padding: "16px" }}
          onClick={closeSelectedPost}
        >

          <div
            className="profile-post-modal rounded-3 shadow"
            role="dialog"
            aria-modal="true"
            aria-label="Post details"
            onClick={e => e.stopPropagation()}
          >
            <div className="profile-post-modal-image">
              <img src={selectedPost.image} alt={`Post by ${selectedPost.user.username}`} />
            </div>

            <div className="profile-post-modal-details">
              <div className="d-flex align-items-center gap-2 p-3 border-bottom">
                <img
                  src={selectedPost.user.profile || "/assets/default1.jpeg"}
                  alt=""
                  className="rounded-circle flex-shrink-0"
                  width="36"
                  height="36"
                  style={{ objectFit: "cover" }}
                />
                <strong className="text-truncate">{selectedPost.user.username}</strong>
                {ismyprofile && <button
                  type="button"
                  className="btn btn-link text-dark p-1 ms-1"
                  aria-label="Post options"
                  title="Post options"
                  onClick={() => {
                    setPostOptionsError("")
                    setPostOptionsOpen(true)
                  }}
                ><i className="bi bi-three-dots" style={{ margin: 0 }}></i></button>}
                <button
                  type="button"
                  className="btn btn-link text-dark p-1 ms-auto"
                  aria-label="Close post"
                  onClick={closeSelectedPost}
                ><i className="bi bi-x-lg" style={{ margin: 0 }}></i></button>
              </div>

              <div className="p-3 border-bottom">
                <strong className="me-2">{selectedPost.user.username}</strong>
                <span>{selectedPost.caption}</span>
              </div>

              <div className="profile-post-comments flex-grow-1 p-3">
                {selectedPostComments.map(comment => (
                  <div className="mb-3" key={comment.id}>
                    <strong className="me-2">{comment.user.username}</strong>
                    <span>{comment.content}</span>
                  </div>
                ))}
                {selectedPostComments.length === 0 && !commentsError && (
                  <div className="small text-secondary">No comments yet.</div>
                )}
                {commentsError && <div className="small text-danger">{commentsError}</div>}
              </div>

              <div className="px-3 py-2 border-top small text-secondary">
                {selectedPost.likes} likes · {selectedPost.comments} comments
              </div>
              <div className="d-flex align-items-center justify-content-between px-3 py-2 border-top">
                <div className="d-flex align-items-center gap-3">
                  <button type="button" className="btn btn-link text-dark p-0" aria-label={selectedPost.liked ? "Unlike post" : "Like post"} onClick={toggleSelectedPostLike}>
                    <i className={selectedPost.liked ? "bi bi-heart-fill text-danger fs-4" : "bi bi-heart fs-4"} style={{ margin: 0 }}></i>
                  </button>
                  <button type="button" className="btn btn-link text-dark p-0" aria-label="Open messages" onClick={() => navigate("/messages")}>
                    <i className="bi bi-chat fs-4" aria-hidden="true" style={{ margin: 0 }}></i>
                  </button>
                  <button type="button" className="btn btn-link text-dark p-0" aria-label="Share post" onClick={() => navigate("/messages")}>
                    <i className="bi bi-send fs-4" aria-hidden="true" style={{ margin: 0 }}></i>
                  </button>
                </div>
                <button type="button" className="btn btn-link text-dark p-0" aria-label={selectedPost.saved ? "Unsave post" : "Save post"} onClick={toggleSelectedPostSave}>
                  <i className={selectedPost.saved ? "bi bi-bookmark-fill text-info fs-4" : "bi bi-bookmark fs-4"} style={{ margin: 0 }}></i>
                </button>
              </div>
              {postActionError && <div className="text-danger small px-3 pb-2">{postActionError}</div>}
            </div>

          </div>

          {postOptionsOpen && ismyprofile && <div
            className="position-fixed top-0 start-0 w-100 h-100 d-flex justify-content-center align-items-center"
            style={{ backgroundColor: "rgba(0,0,0,0.3)", zIndex: 2100 }}
            onClick={event => { event.stopPropagation(); if (!deletingProfilePost) setPostOptionsOpen(false) }}
          >
            <div
              className="bg-white rounded-3 shadow-sm text-center overflow-hidden"
              style={{ width: "min(320px, 90vw)" }}
              role="dialog"
              aria-modal="true"
              aria-label="Post options"
              onClick={event => event.stopPropagation()}
            >
              <button type="button" className="btn w-100 rounded-0 py-3 text-danger fw-semibold border-bottom" onClick={deleteSelectedProfilePost} disabled={deletingProfilePost}>
                {deletingProfilePost ? "Deleting…" : "Delete"}
              </button>
              <button type="button" className="btn w-100 rounded-0 py-3" onClick={() => setPostOptionsOpen(false)} disabled={deletingProfilePost}>
                Cancel
              </button>
              {postOptionsError && <div className="text-danger small px-3 pb-3">{postOptionsError}</div>}
            </div>
          </div>}

        </div>

      )}

      {/* REEL POPUP */}

      {selectedReel && (

        <div
          className="position-fixed top-0 start-0 w-100 h-100 d-flex justify-content-center align-items-center"
          style={{ backgroundColor: "rgba(0,0,0,0.65)", zIndex: 2000, padding: "16px" }}
          onClick={closeSelectedReel}
        >

          <div
            className="profile-post-modal rounded-3 shadow"
            role="dialog"
            aria-modal="true"
            aria-label="Reel details"
            onClick={e => e.stopPropagation()}
          >
            <div className="profile-post-modal-image">
              <video
                key={selectedReel.id}
                src={selectedReel.video}
                className="w-100 h-100"
                controls
                autoPlay
                playsInline
                style={{ objectFit: "contain" }}
              />
            </div>

            <div className="profile-post-modal-details">
              <div className="d-flex align-items-center gap-2 p-3 border-bottom">
                <img
                  src={selectedReel.user.profile || "/assets/default1.jpeg"}
                  alt=""
                  className="rounded-circle flex-shrink-0"
                  width="36"
                  height="36"
                  style={{ objectFit: "cover" }}
                />
                <strong className="text-truncate">{selectedReel.user.username}</strong>
                {ismyprofile && <button
                  type="button"
                  className="btn btn-link text-dark p-1 ms-1"
                  aria-label="Reel options"
                  title="Reel options"
                  onClick={() => {
                    setReelOptionsError("")
                    setReelOptionsOpen(true)
                  }}
                ><i className="bi bi-three-dots" style={{ margin: 0 }}></i></button>}
                <button
                  type="button"
                  className="btn btn-link text-dark p-1 ms-auto"
                  aria-label="Close reel"
                  onClick={closeSelectedReel}
                ><i className="bi bi-x-lg" style={{ margin: 0 }}></i></button>
              </div>

              <div className="p-3 border-bottom">
                <strong className="me-2">{selectedReel.user.username}</strong>
                <span>{selectedReel.caption}</span>
              </div>

              <div className="profile-post-comments flex-grow-1 p-3">
                <div className="small text-secondary">{selectedReel.comments} comments</div>
              </div>

              <div className="px-3 py-2 border-top small text-secondary">
                {selectedReel.likes} likes · {selectedReel.views} views
              </div>
              <div className="d-flex align-items-center px-3 py-2 border-top">
                <button type="button" className="btn btn-link text-dark p-0" aria-label={selectedReel.liked ? "Unlike reel" : "Like reel"} onClick={toggleSelectedReelLike}>
                  <i className={selectedReel.liked ? "bi bi-heart-fill text-danger fs-4" : "bi bi-heart fs-4"} style={{ margin: 0 }}></i>
                </button>
              </div>
              {reelActionError && <div className="text-danger small px-3 pb-2">{reelActionError}</div>}
            </div>

          </div>

          {reelOptionsOpen && ismyprofile && <div
            className="position-fixed top-0 start-0 w-100 h-100 d-flex justify-content-center align-items-center"
            style={{ backgroundColor: "rgba(0,0,0,0.3)", zIndex: 2100 }}
            onClick={event => { event.stopPropagation(); if (!deletingProfileReel) setReelOptionsOpen(false) }}
          >
            <div
              className="bg-white rounded-3 shadow-sm text-center overflow-hidden"
              style={{ width: "min(320px, 90vw)" }}
              role="dialog"
              aria-modal="true"
              aria-label="Reel options"
              onClick={event => event.stopPropagation()}
            >
              <button type="button" className="btn w-100 rounded-0 py-3 text-danger fw-semibold border-bottom" onClick={deleteProfileReel} disabled={deletingProfileReel}>
                {deletingProfileReel ? "Deleting…" : "Delete"}
              </button>
              <button type="button" className="btn w-100 rounded-0 py-3" onClick={() => setReelOptionsOpen(false)} disabled={deletingProfileReel}>
                Cancel
              </button>
              {reelOptionsError && <div className="text-danger small px-3 pb-3">{reelOptionsError}</div>}
            </div>
          </div>}

        </div>

      )}

      {/* FOLLOWERS / FOLLOWING POPUP */}

      {showfollow && (

        <div
          className="position-fixed top-0 start-0 w-100 h-100 d-flex justify-content-center align-items-center"
          style={{
            backgroundColor: "rgba(0,0,0,0.5)",
            zIndex: 2000
          }}
          onClick={() => setshowfollow(false)}
        >

          <div
            className="bg-white rounded-3"
            style={{
              width: "400px",
              maxWidth: "90%",
              height: "500px"
            }}
            onClick={e => e.stopPropagation()}
          >

            {/* POPUP HEADER */}

            <div className="d-flex justify-content-between align-items-center border-bottom">

              <div className="d-flex">

                {follow === "requests" ? <strong className="px-4 py-2">Follow Requests</strong> : <>

                <button
                  className="btn rounded-0 px-4"
                  onClick={() => setfollow("followers")}
                  style={{
                    borderBottom:
                      follow === "followers"
                        ? "2px solid black"
                        : "2px solid transparent"
                  }}
                >
                  Followers
                </button>

                <button
                  className="btn rounded-0 px-4"
                  onClick={() => setfollow("following")}
                  style={{
                    borderBottom:
                      follow === "following"
                        ? "2px solid black"
                        : "2px solid transparent"
                  }}
                >
                  Following
                </button>

                </>}

              </div>

              <button
                className="btn"
                onClick={() => setshowfollow(false)}
              >
                <i className="bi bi-x-lg"></i>
              </button>

            </div>

            {/* FOLLOWERS LIST */}

            {follow === "followers" && (

              <div
                style={{
                  height: "450px",
                  overflowY: "auto"
                }}
              >

                {userfollowers.map(item => (

                  <div
                    key={item.backendUserId}
                    className="d-flex align-items-center px-3 py-3"
                  >

                    <img
                      src={item.user.profile}
                      alt=""
                      className="rounded-circle me-3"
                      width="45"
                      height="45"
                      style={{ objectFit: "cover" }}
                    />

                    <div className="flex-grow-1">

                      <strong>{item.user.username}</strong>

                      <div className="text-muted small">
                        {item.user.name}
                      </div>

                    </div>

                    {ismyprofile && (

                      <button
                        className="btn btn-outline-danger btn-sm"
                        onClick={() => deleteuser(item.backendUserId)}
                        disabled={loadingFollow}
                      >
                        Remove
                      </button>

                    )}

                  </div>

                ))}

                {userfollowers.length === 0 && (
                  <p className="text-center text-muted mt-4">
                    No followers yet
                  </p>
                )}

              </div>

            )}

            {/* FOLLOWING LIST */}

            {follow === "following" && (

              <div
                style={{
                  height: "450px",
                  overflowY: "auto"
                }}
              >

                {userfollowing.map(item => (

                  <div
                    key={item.backendUserId}
                    className="d-flex align-items-center px-3 py-3"
                  >

                    <img
                      src={item.user.profile}
                      alt=""
                      className="rounded-circle me-3"
                      width="45"
                      height="45"
                      style={{ objectFit: "cover" }}
                    />

                    <div className="flex-grow-1">

                      <strong>{item.user.username}</strong>

                      <div className="text-muted small">
                        {item.user.name}
                      </div>

                    </div>

                    {ismyprofile && (

                      <button
                        className="btn btn-outline-danger btn-sm"
                        onClick={() => deleteuser(item.backendUserId)}
                        disabled={loadingFollow}
                      >
                        Remove
                      </button>

                    )}

                  </div>

                ))}

                {userfollowing.length === 0 && (
                  <p className="text-center text-muted mt-4">
                    Not following anyone yet
                  </p>
                )}

              </div>

            )}

            {follow === "requests" && ismyprofile && <div style={{ height: "450px", overflowY: "auto" }}>
              {incomingRequests.map(request => <div key={request.followerId} className="d-flex align-items-center px-3 py-3 border-bottom">
                <button type="button" className="btn p-0 border-0 bg-transparent d-flex align-items-center text-start flex-grow-1 min-w-0" onClick={() => { setshowfollow(false); navigate(`/userprofile/${request.followerId}`) }}>
                  <img src={request.profile || "/assets/default1.jpeg"} alt="" className="rounded-circle me-3 flex-shrink-0" width="45" height="45" style={{ objectFit: "cover" }} onError={event => { event.currentTarget.onerror = null; event.currentTarget.src = "/assets/default1.jpeg" }} />
                  <span className="text-truncate"><strong className="d-block">{request.username}</strong>{request.name && <span className="text-muted small">{request.name}</span>}</span>
                </button>
                <div className="d-flex gap-2 ms-2 flex-shrink-0">
                  <button type="button" className="btn btn-primary btn-sm" onClick={() => resolveRequest(request.followerId, true)} disabled={loadingFollow}>Accept</button>
                  <button type="button" className="btn btn-outline-secondary btn-sm" onClick={() => resolveRequest(request.followerId, false)} disabled={loadingFollow}>Delete</button>
                </div>
              </div>)}
              {!incomingRequests.length && <p className="text-center text-muted mt-4">No follow requests</p>}
              {followError && <div className="text-danger small text-center px-3" role="alert">{followError}</div>}
            </div>}

          </div>

        </div>

      )}

      {(deleteConfirmOpen || deleteOtpModalOpen) && <div className="homie-edit-overlay" style={{ zIndex: 2200 }} onClick={() => { if (!deleteAccountLoading) { setDeleteConfirmOpen(false); setDeleteOtpModalOpen(false) } }}>
        <div className="homie-edit-dialog bg-white rounded-3 p-4 w-100" style={{ width: "min(440px, 94vw)" }} role="dialog" aria-modal="true" aria-labelledby="account-delete-title" onClick={event => event.stopPropagation()}>
          {deleteConfirmOpen ? <>
            <h5 id="account-delete-title" className="mb-3">Delete Account?</h5>
            <p className="text-muted">Permanently remove your HOMIE account and its associated content. This action cannot be undone.</p>
            {deleteAccountError && <div className="text-danger small mb-3" role="alert">{deleteAccountError}</div>}
            <div className="d-flex justify-content-end gap-2 mt-4">
              <button type="button" className="btn btn-light border rounded-3" onClick={() => setDeleteConfirmOpen(false)} disabled={deleteAccountLoading}>Cancel</button>
              <button type="button" className="btn btn-danger rounded-3" onClick={() => requestAccountDeletionCode()} disabled={deleteAccountLoading}>{deleteAccountLoading ? "Sending code…" : "Delete Account"}</button>
            </div>
          </> : <>
            <h5 className="mb-3">Verify Account Deletion</h5>
            <p className="text-muted small">{deleteAccountMessage}</p>
            <input type="text" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6} className="form-control mb-2" placeholder="6-digit email code" value={deleteAccountOtp} onChange={event => setDeleteAccountOtp(event.target.value.replace(/\D/g, "").slice(0, 6))} disabled={deleteAccountLoading} />
            {deleteAccountError && <div className="text-danger small mb-2" role="alert">{deleteAccountError}</div>}
            <div className="d-flex justify-content-between align-items-center mt-2">
              <button type="button" className="btn btn-link p-0 small" onClick={() => requestAccountDeletionCode(true)} disabled={deleteAccountLoading || deleteAccountResendIn > 0}>{deleteAccountResendIn > 0 ? `Resend code in ${deleteAccountResendIn}s` : "Resend code"}</button>
              <div className="d-flex gap-2"><button type="button" className="btn btn-light border rounded-3" onClick={() => setDeleteOtpModalOpen(false)} disabled={deleteAccountLoading}>Cancel</button><button type="button" className="btn btn-danger rounded-3" onClick={confirmAccountDeletion} disabled={deleteAccountLoading || deleteAccountOtp.length !== 6}>{deleteAccountLoading ? "Deleting…" : "Verify and delete"}</button></div>
            </div>
          </>}
        </div>
      </div>}

    </div>

  )
}

export default Userprofiletemplate
