
import React, { useState, useEffect } from "react";
import Userprofiletemplate from "./Userprofiletemplate";
import { useParams } from "react-router-dom";

import {
    getCurrentUser,
    getUserById,
    getPosts,
    getReels
} from "./services/api";

function Profile({ following, setfollowing }) {

    const [userprofile, setuserprofile] = useState(null);
    const [post, setpost] = useState([]);
    const [reel, setreel] = useState([]);
    const [error, seterror] = useState("");

    const { id } = useParams();

    useEffect(() => {

        async function fetchProfile() {

            try {
                seterror("");
                setuserprofile(null);

                const backendUser = id ? await getUserById(id) : await getCurrentUser();
                setuserprofile({
                    backendUserId: backendUser.id,
                    user: {
                        id: backendUser.id,
                        username: backendUser.username,
                        name: backendUser.name || backendUser.username,
                        bio: backendUser.bio || "",
                        profile: backendUser.profile || "/assets/default1.jpeg",
                        privateAccount: Boolean(backendUser.privateAccount),
                        verified: Boolean(backendUser.verified)
                    }
                });

            } catch (err) {
                console.error(err);
                seterror(err.message);
            }
        }

        fetchProfile();

    }, [id]);

    // Get posts
    useEffect(() => {

        getPosts()
            .then(setpost)
            .catch(console.error);

    }, []);

    useEffect(() => {
        const refreshContent = () => {
            getPosts().then(setpost).catch(console.error)
            getReels().then(setreel).catch(console.error)
        }
        window.addEventListener("homie:follow-changed", refreshContent)
        return () => window.removeEventListener("homie:follow-changed", refreshContent)
    }, [])

    // Get reels
    useEffect(() => {

        getReels()
            .then(setreel)
            .catch(console.error);

    }, []);

    if (error) {
        return <div className="container mt-4">{error}</div>;
    }

    if (!userprofile) {
        return <div className="container mt-4">Loading profile...</div>;
    }

    const userfilter = post.filter(
        item =>
            Number(item.user.id) === Number(userprofile.user.id)
    );

    const reelfilter = reel.filter(
        item =>
            Number(item.user.id) === Number(userprofile.user.id)
    );

    function removePost(postId) {
        setpost(current => current.filter(item => item.id !== postId));
    }

    function removeReel(reelId) {
        setreel(current => current.filter(item => item.id !== reelId));
    }

    return (
        <Userprofiletemplate
            Userprofiledata={userprofile}
            userPosts={userfilter}
            userreels={reelfilter}
            onDeletePost={removePost}
            onDeleteReel={removeReel}
            following={following}
            setfollowing={setfollowing}
        />
    );
}

export default Profile;
